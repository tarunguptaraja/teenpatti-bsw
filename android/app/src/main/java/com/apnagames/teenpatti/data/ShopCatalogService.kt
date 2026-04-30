package com.apnagames.teenpatti.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class ShopCatalog(
    val currency: String, val tabs: List<ShopTab>
)

data class ShopTab(
    val id: String,
    val title: String,
    val badge: String? = null,
    val leftPromo: ShopPromoCard? = null,
    val hero: ShopHeroCard? = null,
    val items: List<ShopProduct> = emptyList()
)

data class ShopPromoCard(
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val imageKey: String,
    val ribbonKey: String? = null,
    val accentText: String? = null
)

data class ShopHeroCard(
    val title: String,
    val chipValue: String,
    val collectNow: String,
    val goldBonus: String,
    val benefits: List<String>,
    val priceLabel: String,
    val strikeLabel: String? = null,
    val helpLabel: String? = null,
    val ribbonKey: String? = null
)

data class ShopProduct(
    val id: String,
    val quantity: String,
    val price: String,
    val strikePrice: String? = null,
    val badge: String? = null,
    val imageKey: String,
    val theme: String? = null
)

object ShopCatalogService {
    private val client get() = HttpClientProvider.client
    private val localCatalog: ShopCatalog by lazy {
        parseCatalog(JSONObject(DEFAULT_SHOP_CATALOG_JSON))
    }

    fun localFallbackCatalog(): ShopCatalog = localCatalog

    suspend fun fetch(baseHttpUrl: String = BackendConfig.httpUrl()): Result<ShopCatalog> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url("${baseHttpUrl.trimEnd('/')}/v1/shop/catalog").get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Shop API failed (${resp.code})")
                    val body = resp.body?.string().orEmpty()
                    parseCatalog(JSONObject(body))
                }
            }
        }

    private fun parseCatalog(root: JSONObject): ShopCatalog {
        val tabsArr = root.optJSONArray("tabs") ?: JSONArray()
        return ShopCatalog(
            currency = root.optString("currency", "INR"), tabs = List(tabsArr.length()) { i ->
                parseTab(
                    tabsArr.optJSONObject(i) ?: JSONObject()
                )
            })
    }

    private fun parseTab(obj: JSONObject): ShopTab {
        return ShopTab(
            id = obj.optString("id"),
            title = obj.optString("title"),
            badge = obj.optString("badge").takeIf { it.isNotBlank() },
            leftPromo = obj.optJSONObject("left_promo")?.let { promo ->
                ShopPromoCard(
                    title = promo.optString("title"),
                    subtitle = promo.optString("subtitle"),
                    ctaLabel = promo.optString("cta_label", "Open"),
                    imageKey = promo.optString("image_key"),
                    ribbonKey = promo.optString("ribbon_key").takeIf { it.isNotBlank() },
                    accentText = promo.optString("accent_text").takeIf { it.isNotBlank() })
            },
            hero = obj.optJSONObject("hero")?.let { hero ->
                ShopHeroCard(
                    title = hero.optString("title"),
                    chipValue = hero.optString("chip_value"),
                    collectNow = hero.optString("collect_now"),
                    goldBonus = hero.optString("gold_bonus"),
                    benefits = hero.optJSONArray("benefits").toStringList(),
                    priceLabel = hero.optString("price_label"),
                    strikeLabel = hero.optString("strike_label").takeIf { it.isNotBlank() },
                    helpLabel = hero.optString("help_label").takeIf { it.isNotBlank() },
                    ribbonKey = hero.optString("ribbon_key").takeIf { it.isNotBlank() })
            },
            items = obj.optJSONArray("items").toProducts()
        )
    }

    private fun JSONArray?.toProducts(): List<ShopProduct> {
        val arr = this ?: return emptyList()
        return List(arr.length()) { i ->
            val o = arr.optJSONObject(i) ?: JSONObject()
            ShopProduct(
                id = o.optString("id"),
                quantity = o.optString("quantity"),
                price = o.optString("price"),
                strikePrice = o.optString("strike_price").takeIf { it.isNotBlank() },
                badge = o.optString("badge").takeIf { it.isNotBlank() },
                imageKey = o.optString("image_key"),
                theme = o.optString("theme").takeIf { it.isNotBlank() })
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        val arr = this ?: return emptyList()
        return List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
    }

    private const val DEFAULT_SHOP_CATALOG_JSON = """
        {
          "currency": "INR",
          "tabs": [
            {
              "id": "chips",
              "title": "Chips",
              "badge": "",
              "left_promo": {
                "title": "Gold Pass",
                "subtitle": "12 Crore\nGet 20L Daily",
                "cta_label": "Know More",
                "image_key": "gold_pass",
                "ribbon_key": "red"
              },
              "items": [
                { "id": "chips_8l", "quantity": "8 L", "price": "₹5", "strike_price": "₹10", "badge": "200% EXTRA", "image_key": "chips_stack_1", "theme": "offer" },
                { "id": "chips_3cr", "quantity": "3 Cr", "price": "₹99", "strike_price": "₹220", "badge": "400% EXTRA", "image_key": "chips_stack_2", "theme": "offer" },
                { "id": "chips_7cr", "quantity": "7 Cr", "price": "₹199", "strike_price": "₹497.5", "badge": "500% EXTRA", "image_key": "chips_stack_3", "theme": "offer" },
                { "id": "chips_9cr", "quantity": "9 Cr", "price": "₹590", "image_key": "chips_stack_4", "theme": "default" },
                { "id": "chips_54l", "quantity": "54 L", "price": "₹59", "image_key": "chips_stack_1", "theme": "default" },
                { "id": "chips_1_2cr", "quantity": "1.2 Cr", "price": "₹99", "image_key": "chips_stack_2", "theme": "default" },
                { "id": "chips_4cr", "quantity": "4 Cr", "price": "₹295", "image_key": "chips_stack_3", "theme": "default" },
                { "id": "chips_19_2cr", "quantity": "19.2 Cr", "price": "₹1180", "image_key": "chips_stack_4", "theme": "default" }
              ]
            },
            {
              "id": "gold_pass",
              "title": "Gold Pass",
              "badge": "HOT",
              "hero": {
                "title": "Get Benefits worth ₹5,000 at ₹499",
                "chip_value": "12Cr",
                "collect_now": "6 Cr",
                "gold_bonus": "20 L x 30 Days",
                "benefits": ["Chips Protection", "All Gifts Free", "No House Fee"],
                "price_label": "₹499/Month",
                "strike_label": "₹5,000",
                "help_label": "Help Video",
                "ribbon_key": "red"
              },
              "items": []
            },
            {
              "id": "gems",
              "title": "Gems",
              "left_promo": {
                "title": "Frames & Gifts",
                "subtitle": "with Gems",
                "cta_label": "Unlock Now",
                "image_key": "gems_promo",
                "ribbon_key": "magenta",
                "accent_text": "NEW"
              },
              "items": [
                { "id": "gems_200", "quantity": "200", "price": "₹169", "image_key": "gems_pile_01", "theme": "gems" },
                { "id": "gems_1100", "quantity": "1,100", "price": "₹699", "image_key": "gems_pile_02", "theme": "gems" },
                { "id": "gems_6200", "quantity": "6,200", "price": "₹2,999", "image_key": "gems_pile_04", "theme": "gems" },
                { "id": "gems_550", "quantity": "550", "price": "₹399", "image_key": "gems_pile_01", "theme": "gems" },
                { "id": "gems_2900", "quantity": "2,900", "price": "₹1,499", "image_key": "gems_pile_03", "theme": "gems" },
                { "id": "gems_13500", "quantity": "13,500", "price": "₹5,499", "image_key": "gems_pile_04", "theme": "gems" }
              ]
            }
          ]
        }
    """
}
