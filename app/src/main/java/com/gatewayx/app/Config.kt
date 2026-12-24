package com.gatewayx.app

object Config {
    // Apne server ka HTTPS URL yaha daalo (bina last slash ke)
    const val SERVER_URL = "https://owner-pannel-01-payment-gateway.onrender.com"
    const val TELEGRAM_URL = "https://t.me/iflexxcoding_expert"

    // Sample SMS jo bank ke format ke roop me dikhaya jayega
    const val SAMPLE_SMS =
        "Rs. 185.00 debited from Airtel Payments Bank a/c Txn ID 206899215004 Bal:1.17 Call 180023400 for help"

    fun endpointsText(): String = """
GET   $SERVER_URL/verify?utr=...      one-time verify
GET   $SERVER_URL/server?utr=...      lookup (unlimited)
GET   $SERVER_URL/payments            payment list
POST  $SERVER_URL/orders              naya order banao
GET   $SERVER_URL/orders              orders ka status
POST  $SERVER_URL/app/sms             phone SMS bhejta hai
POST  $SERVER_URL/app/heartbeat       phone live status
HEADER  X-Api-Key: <tumhari key>
""".trimIndent()
}
