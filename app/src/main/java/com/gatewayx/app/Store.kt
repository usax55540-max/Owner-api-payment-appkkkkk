package com.gatewayx.app

import android.content.Context
import org.json.JSONArray

// Phone ka local storage: login token, bank, API key aur offline SMS queue
class Store(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("gatewayx", Context.MODE_PRIVATE)

    var token: String?
        get() = p.getString("token", null)
        set(v) { p.edit().putString("token", v).apply() }

    var username: String?
        get() = p.getString("username", null)
        set(v) { p.edit().putString("username", v).apply() }

    var bank: String?
        get() = p.getString("bank", null)
        set(v) { p.edit().putString("bank", v).apply() }

    var apiKey: String?
        get() = p.getString("apikey", null)
        set(v) { p.edit().putString("apikey", v).apply() }

    @Synchronized
    fun queue(): List<String> {
        val arr = JSONArray(p.getString("queue", "[]") ?: "[]")
        return List(arr.length()) { arr.getString(it) }
    }

    @Synchronized
    fun enqueue(body: String) {
        val l = queue().toMutableList()
        l.add(body)
        save(l)
    }

    @Synchronized
    fun remove(body: String) {
        val l = queue().toMutableList()
        l.remove(body)
        save(l)
    }

    private fun save(l: List<String>) {
        p.edit().putString("queue", JSONArray(l).toString()).apply()
    }

    fun clear() {
        p.edit().clear().apply()
    }
}
