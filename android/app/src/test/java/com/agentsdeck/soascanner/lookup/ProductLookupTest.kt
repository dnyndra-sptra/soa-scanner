package com.agentsdeck.soascanner.lookup

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProductLookupTest {
    private val multiJson = """
        {"success":true,"message":"SOA Product list!","total":4,"data":[
          {"DESCRIPTION":"LAUT BERCERITA CET. KE-100 COVER COKELAT","NAME":"LAUT BERCERITA CET. KE-100 COVER COKELAT","BARCODE":"9786024246945D1","AUTHOR":"LEILA S. CHUDORI","PRODUCT":"5639285082","ITEMID":"592502470","DEPT":"DEP NOVELS","ITEMGROUPID":"BK_CO_DTP","DATAAREAID":"gam","PRICE":"150000.0000"},
          {"DESCRIPTION":"LAUT BERCERITA SC COVER LAUT","NAME":"LAUT BERCERITA SC COVER LAUT","BARCODE":"9786024246945D","AUTHOR":"LEILA S. CHUDORI","PRODUCT":"5637244641","ITEMID":"591701418","DEPT":"DEP NOVELS","ITEMGROUPID":"BK_CO_DTP","DATAAREAID":"gam","PRICE":"115000.0000"},
          {"DESCRIPTION":"LAUT BERCERITA EDISI FILM (MERAH)","NAME":"LAUT BERCERITA EDISI FILM (MERAH)","BARCODE":"9786024246945D2","AUTHOR":"LEILA S. CHUDORI","PRODUCT":"5640167076","ITEMID":"592602618","DEPT":"DEP NOVELS","ITEMGROUPID":"BK_CO_DTP","DATAAREAID":"gam","PRICE":"150000.0000"},
          {"DESCRIPTION":"LAUT BERCERITA HC","NAME":"LAUT BERCERITA HC","BARCODE":"9786024818722","AUTHOR":"LEILA S. CHUDORI","PRODUCT":"5637245420","ITEMID":"592202050","DEPT":"DEP NOVELS","ITEMGROUPID":"BK_CO_DTP","DATAAREAID":"gam","PRICE":"190000.0000"}
        ]}
    """.trimIndent()

    private val singleJson = """
        {"success":true,"message":"SOA Product list!","total":1,"data":[
          {"DESCRIPTION":"","NAME":"SEULGI FLOWER POT 13H ROSE ORANGE ST","BARCODE":"","ITEMID":"208405222","PRICE":"69900.0000"}
        ]}
    """.trimIndent()

    @Test fun parser_picks_exact_itemid_match_among_many() {
        val r = ProductSearchParser.parse(200, multiJson, "592602618")
        assertTrue(r is LookupResult.Found)
        r as LookupResult.Found
        assertEquals("LAUT BERCERITA EDISI FILM (MERAH)", r.name)
        assertEquals("592602618", r.itemId)
    }

    @Test fun parser_picks_exact_barcode_match() {
        val r = ProductSearchParser.parse(200, multiJson, "9786024246945D")
        assertTrue(r is LookupResult.Found)
        assertEquals("LAUT BERCERITA SC COVER LAUT", (r as LookupResult.Found).name)
    }

    @Test fun parser_is_ambiguous_when_no_exact_and_multiple() {
        assertEquals(LookupResult.NotFound, ProductSearchParser.parse(200, multiJson, "LAUT"))
    }

    @Test fun parser_requires_exact_match_even_when_only_one_result() {
        val r = ProductSearchParser.parse(200, singleJson, "208405222")
        assertTrue(r is LookupResult.Found)
        assertEquals("SEULGI FLOWER POT 13H ROSE ORANGE ST", (r as LookupResult.Found).name)
        // satu hasil tapi tidak persis sama (pencarian fuzzy) → tidak dipakai, nama tidak menebak
        assertEquals(LookupResult.NotFound, ProductSearchParser.parse(200, singleJson, "999"))
    }

    @Test fun parser_handles_status_codes_and_bad_json() {
        assertEquals(LookupResult.NotFound, ProductSearchParser.parse(404, """{"success":false,"message":"No data available in store !","total":0,"data":[]}""", "x"))
        assertEquals(LookupResult.NotFound, ProductSearchParser.parse(200, """{"success":false,"message":"No data available in store !","total":0,"data":[]}""", "x"))
        assertEquals(LookupResult.AuthError(401), ProductSearchParser.parse(401, """{"status":false,"message":"Error, parameter cant empty"}""", "x"))
        assertEquals(LookupResult.AuthError(403), ProductSearchParser.parse(403, "", "x"))
        assertTrue(ProductSearchParser.parse(500, "oops", "x") is LookupResult.Failed)
        assertTrue(ProductSearchParser.parse(200, "<html>not json</html>", "x") is LookupResult.Failed)
        assertTrue(ProductSearchParser.parse(200, """{"success":true,"data":[]}""", "x") == LookupResult.NotFound)
    }

    @Test fun client_posts_expected_payload_and_url() = runBlocking {
        var url = ""
        var body = ""
        val client = ProductLookupClient(
            config = { LookupConfig("https://soaapps.gramedia.id/api/soa/v1/", "10372", "gam") },
            transport = { u, b ->
                url = u
                body = b
                LookupHttpResponse(200, multiJson)
            }
        )
        val res = client.lookup("592502470")
        assertTrue(res is LookupResult.Found)
        assertEquals("LAUT BERCERITA CET. KE-100 COVER COKELAT", (res as LookupResult.Found).name)
        assertEquals("https://soaapps.gramedia.id/api/soa/v1/info/searchitemproducts", url)
        val json = JSONObject(body)
        assertEquals("10372", json.getString("StoreNumber"))
        assertEquals("592502470", json.getString("Keyword"))
        assertEquals("gam", json.getString("Entity"))
        assertFalse(json.has("password"))
    }

    @Test fun client_wraps_transport_exception_as_failed() = runBlocking {
        val client = ProductLookupClient(
            config = { LookupConfig("https://example.invalid/", "1", "gam") },
            transport = { _, _ -> throw java.io.IOException("timeout") }
        )
        val res = client.lookup("123")
        assertTrue(res is LookupResult.Failed)
    }

    @Test fun client_accepts_base_url_without_trailing_slash() = runBlocking {
        var url = ""
        val client = ProductLookupClient(
            config = { LookupConfig("https://example.invalid/api", "1", "gam") },
            transport = { u, _ -> url = u; LookupHttpResponse(404, "") }
        )
        client.lookup("1")
        assertEquals("https://example.invalid/api/info/searchitemproducts", url)
    }
}
