package com.harmoni.pos.order.util

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.harmoni.pos.order.data.model.Category
import com.harmoni.pos.order.data.model.Product
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.lang.reflect.Type

object JsonCache {

    private val GSON = Gson()
    private const val CATEGORY_FILE = "category_cache.json"
    private const val PRODUCT_PREFIX = "product_cache_"

    private fun cacheDir(context: Context): File = context.cacheDir

    @JvmStatic
    fun readCategories(context: Context): List<Category>? =
        read(cacheDir(context), CATEGORY_FILE, object : TypeToken<List<Category>>() {}.type)

    @JvmStatic
    fun writeCategories(context: Context, categories: List<Category>) {
        write(cacheDir(context), CATEGORY_FILE, categories)
    }

    @JvmStatic
    fun readProducts(context: Context, categoryId: Int): List<Product>? =
        read(
            cacheDir(context),
            PRODUCT_PREFIX + categoryId + ".json",
            object : TypeToken<List<Product>>() {}.type,
        )

    @JvmStatic
    fun writeProducts(context: Context, categoryId: Int, products: List<Product>) {
        write(cacheDir(context), PRODUCT_PREFIX + categoryId + ".json", products)
    }

    @JvmStatic
    fun clear(context: Context) {
        val dir = cacheDir(context)
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (f.name.endsWith(".json")) {
                f.delete()
            }
        }
    }

    private fun <T> read(dir: File, name: String, type: Type): T? {
        val file = File(dir, name)
        if (!file.exists()) return null
        return try {
            BufferedReader(FileReader(file)).use { reader ->
                GSON.fromJson(reader, type)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun write(dir: File, name: String, data: Any) {
        val file = File(dir, name)
        try {
            BufferedWriter(FileWriter(file)).use { writer ->
                GSON.toJson(data, writer)
            }
        } catch (_: Exception) {
        }
    }
}
