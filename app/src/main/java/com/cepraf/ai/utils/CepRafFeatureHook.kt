package com.cepraf.ai.utils

import android.app.Activity
import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.cepraf.ai.R
import com.cepraf.ai.data.FavoritesManager
import com.cepraf.ai.network.ApiClient
import com.cepraf.ai.ui.OrdersActivity
import com.cepraf.ai.ui.ProfileActivity
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object CepRafFeatureHook {
    fun attachHome(
        activity: AppCompatActivity,
        onQueryChanged: (String, Boolean) -> Unit,
        firstBookSummaryInput: () -> Pair<String, String>?
    ) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        if (root.findViewWithTag<View>("cepraf_bar") != null) return

        val density = activity.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val navy = android.graphics.Color.parseColor("#112240")
        val cardBg = android.graphics.Color.parseColor("#1D3557")
        val accent = android.graphics.Color.parseColor("#E07A22")
        val textLight = android.graphics.Color.parseColor("#F8FAFC")
        val hintLight = android.graphics.Color.parseColor("#CBD5E1")

        fun pillBg(fillColor: Int, strokeColor: Int = android.graphics.Color.TRANSPARENT, radiusDp: Float = 18f) =
            android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = radiusDp * density
                setColor(fillColor)
                if (strokeColor != android.graphics.Color.TRANSPARENT) {
                    setStroke(dp(1), strokeColor)
                }
            }

        val bar = HorizontalScrollView(activity).apply {
            tag = "cepraf_bar"
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(navy)
            setPadding(dp(12), dp(36), dp(12), dp(10))
        }

        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        var onlyFav = false

        val etSearch = EditText(activity).apply {
            hint = "Kitap veya yazar ara..."
            setHintTextColor(hintLight)
            setTextColor(textLight)
            textSize = 13f
            isSingleLine = true
            background = pillBg(cardBg, android.graphics.Color.parseColor("#334E78"), 18f)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            layoutParams = LinearLayout.LayoutParams(dp(190), dp(40)).apply {
                marginEnd = dp(8)
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    onQueryChanged(s?.toString()?.trim().orEmpty(), onlyFav)
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        fun makeChip(label: String, bgColor: Int, strokeColor: Int = android.graphics.Color.TRANSPARENT): TextView =
            TextView(activity).apply {
                text = label
                textSize = 12.5f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(textLight)
                gravity = Gravity.CENTER
                isSingleLine = true
                background = pillBg(bgColor, strokeColor, 18f)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(40)
                ).apply {
                    marginEnd = dp(8)
                }
            }

        val btnFav = makeChip("Favoriler", cardBg, android.graphics.Color.parseColor("#334E78")).apply {
            setOnClickListener {
                onlyFav = !onlyFav
                text = if (onlyFav) "Favoriler ✓" else "Favoriler"
                background = pillBg(
                    if (onlyFav) accent else cardBg,
                    if (onlyFav) accent else android.graphics.Color.parseColor("#334E78"),
                    18f
                )
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                FavoritesManager.syncFromFirestore(activity, uid) {
                    onQueryChanged(etSearch.text?.toString()?.trim().orEmpty(), onlyFav)
                }
            }
        }

        val btnAi = makeChip("Günün AI", accent).apply {
            setOnClickListener {
                val info = firstBookSummaryInput() ?: ("CepRaf AI" to "Klasik eser")
                Toast.makeText(activity, "AI özet hazırlanıyor...", Toast.LENGTH_SHORT).show()
                CoroutineScope(Dispatchers.Main).launch {
                    val note = withContext(Dispatchers.IO) {
                        runCatching {
                            ApiClient.askGemini("${info.first} (${info.second}) için 2 cümlelik Türkçe okuma notu yaz.")
                        }.getOrElse {
                            "Kısa okuma notu: ${info.first} - ${info.second}"
                        }
                    }
                    val tvSummary = root.findViewById<TextView>(R.id.tvDailyAiSummary)
                    val tvTitle = root.findViewById<TextView>(R.id.tvDailyAiTitle)
                    val card = root.findViewById<View>(R.id.cardDailyAi)
                    tvTitle?.text = "Günün Kitabı: ${info.first}"
                    tvSummary?.text = note
                    card?.visibility = View.VISIBLE
                    Toast.makeText(activity, note, Toast.LENGTH_LONG).show()
                }
            }
        }

        val btnProf = makeChip("Siparişler", cardBg, android.graphics.Color.parseColor("#334E78")).apply {
            setOnClickListener {
                activity.startActivity(Intent(activity, OrdersActivity::class.java))
            }
        }

        listOf(etSearch, btnFav, btnAi, btnProf).forEach { row.addView(it) }
        bar.addView(row)

        val firstChild = root.getChildAt(0)
        if (firstChild is ViewGroup) {
            firstChild.addView(bar, 0)
        }
    }

    fun attachProfile(activity: Activity) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val etName = activity.findViewById<EditText>(R.id.etProfileName)
        val etEmail = activity.findViewById<EditText>(R.id.etProfileEmail)
        activity.findViewById<View>(R.id.btnUpdateProfile)?.setOnClickListener {
            AccountOrderHelper.updateProfile(
                uid,
                etName?.text?.toString().orEmpty(),
                etEmail?.text?.toString().orEmpty()
            ) { _, msg -> Toast.makeText(activity, msg, Toast.LENGTH_LONG).show() }
        }
        activity.findViewById<View>(R.id.btnResetPassProfile)?.setOnClickListener {
            val mail = etEmail?.text?.toString()?.ifBlank { FirebaseAuth.getInstance().currentUser?.email }.orEmpty()
            if (mail.isBlank()) {
                Toast.makeText(activity, "E-posta bulunamadi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AccountOrderHelper.sendPasswordReset(mail) { _, msg ->
                Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
            }
        }
        activity.findViewById<View>(R.id.btnDeactivateAccount)?.setOnClickListener {
            AccountOrderHelper.deactivateAccount(uid) { _, msg ->
                Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
                activity.finish()
            }
        }
        val tvOrders = TextView(activity).apply {
            textSize = 12f
            setPadding(24, 16, 24, 24)
            text = "Siparis gecmisi yukleniyor..."
        }
        (root.getChildAt(0) as? ViewGroup)?.addView(tvOrders)
        AccountOrderHelper.loadUserOrders(uid) { rows ->
            tvOrders.text = if (rows.isEmpty()) "Siparis gecmisi bos." else "Siparis Gecmisi:\n" + rows.joinToString("\n")
        }
    }

    fun handleMenu(activity: AppCompatActivity, itemId: Int): Boolean = when (itemId) {
        R.id.action_profile -> {
            activity.startActivity(Intent(activity, OrdersActivity::class.java))
            true
        }
        else -> false
    }

    fun bindRecycler(rv: RecyclerView?) { rv?.setHasFixedSize(false) }
    fun prepareMenu(menu: Menu?) { menu?.size() }



    private fun saveFavoriteTitle(ctx: android.content.Context, bookId: String, title: String, added: Boolean) {
        val prefs = ctx.getSharedPreferences("cepraf_fav_titles", android.content.Context.MODE_PRIVATE)
        val set = prefs.getStringSet("titles", emptySet())?.toMutableSet() ?: mutableSetOf()
        val normTitle = title.trim().lowercase()
        val normId = bookId.trim().lowercase()
        if (added) {
            if (normTitle.isNotBlank()) set.add(normTitle)
            if (normId.isNotBlank()) set.add(normId)
        } else {
            set.removeAll { it.contains(normTitle) || it.contains(normId) }
            val favPrefs = ctx.getSharedPreferences("cepraf_favorites_prefs", android.content.Context.MODE_PRIVATE)
            val ed = favPrefs.edit()
            favPrefs.all.forEach { (k, v) ->
                when (v) {
                    is Set<*> -> {
                        val next = v.mapNotNull { it?.toString() }.filterNot { item ->
                            val low = item.lowercase()
                            (normId.isNotBlank() && low.contains(normId)) || (normTitle.isNotBlank() && low.contains(normTitle))
                        }.toSet()
                        ed.putStringSet(k, next)
                    }
                }
            }
            ed.apply()
        }
        prefs.edit().putStringSet("titles", set).apply()
    }

    private fun isBookFavoritedNow(ctx: android.content.Context, bookId: String, title: String): Boolean {
        val local = FavoritesManager.getLocalFavorites(ctx).map { it.trim().lowercase() }
        val prefsFav = ctx.getSharedPreferences("cepraf_favorites_prefs", android.content.Context.MODE_PRIVATE)
        val favVals = prefsFav.all.values.flatMap { v ->
            when (v) {
                is Collection<*> -> v.mapNotNull { it?.toString() }
                else -> listOfNotNull(v?.toString())
            }
        }.map { it.trim().lowercase() }
        val prefsTitles = ctx.getSharedPreferences("cepraf_fav_titles", android.content.Context.MODE_PRIVATE)
        val titleSet = prefsTitles.getStringSet("titles", emptySet()).orEmpty().map { it.trim().lowercase() }
        val candidates = listOf(bookId, title).map { it.trim().lowercase() }.filter { it.isNotBlank() }
        val all = (local + favVals + titleSet).toSet()
        return candidates.any { c -> all.contains(c) || all.any { a -> a.length >= 4 && (c.contains(a) || a.contains(c)) } }
    }

    fun refreshOnResume(activity: AppCompatActivity) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val isFavMode = root.findViewWithTag<View>("cepraf_bar_fav") != null
        val q = findEditText(root)?.text?.toString().orEmpty()
        if (isFavMode || q.isNotBlank()) {
            val rv = findRecyclerView(root) ?: return
            rv.post { applyBookFilter(activity, q, isFavMode) }
        }
    }

    private fun getFavoriteMatchers(activity: AppCompatActivity): Set<String> {
        val prefsTitles = activity.getSharedPreferences("cepraf_fav_titles", android.content.Context.MODE_PRIVATE)
        val cachedTitles = prefsTitles.getStringSet("titles", emptySet()).orEmpty()
        val prefsFav = activity.getSharedPreferences("cepraf_favorites_prefs", android.content.Context.MODE_PRIVATE)
        val favValues = prefsFav.all.values.flatMap { v ->
            when (v) {
                is Collection<*> -> v.mapNotNull { it?.toString() }
                else -> listOfNotNull(v?.toString())
            }
        }
        val local = FavoritesManager.getLocalFavorites(activity)
        val raw = (cachedTitles + favValues + local).map { it.trim().lowercase() }.filter { it.length >= 2 }
        val expanded = mutableSetOf<String>()
        raw.forEach { entry ->
            expanded.add(entry)
            val words = entry.split(" ").map { it.trim() }.filter { it.length >= 4 }
            if (words.size >= 2) expanded.add(words.take(2).joinToString(" "))
        }
        return expanded
    }

    fun toggleFavoriteBook(view: View, bookId: String, title: String) {
        val ctx = view.context
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        FavoritesManager.toggleFavorite(ctx, bookId, uid) { isFavNow, _ ->
            val msg = if (isFavNow) "$title favorilere eklendi" else "$title favorilerden çıkarıldı"
            saveFavoriteTitle(ctx, bookId, title, isFavNow)
            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
            val act = ctx as? AppCompatActivity
            val root = act?.findViewById<ViewGroup>(android.R.id.content)
            val bar = root?.findViewWithTag<View>("cepraf_bar") ?: root?.findViewWithTag<View>("cepraf_bar_fav")
            if (act != null && bar?.tag == "cepraf_bar_fav") {
                applyBookFilter(act, findEditText(bar)?.text?.toString().orEmpty(), true)
            }
        }
    }

    private fun tryFilterAdapter(
        activity: AppCompatActivity,
        rv: RecyclerView,
        query: String,
        onlyFavorites: Boolean,
        favSet: Set<String>
    ): Int? {
        val adapter = rv.adapter ?: return null
        val directMethod = runCatching {
            adapter.javaClass.getMethod("applyCeprafFilter", String::class.java, Boolean::class.javaPrimitiveType, Set::class.java)
        }.getOrNull()
        if (directMethod != null) {
            val res = runCatching { directMethod.invoke(adapter, query, onlyFavorites, favSet) as? Int }.getOrNull()
            if (res != null) return res
        }
        val cacheField = runCatching {
            adapter.javaClass.getDeclaredField("ceprafAllItems").apply { isAccessible = true }
        }.getOrNull()

        val listField = listOf("books", "items", "bookList", "filteredBooks", "allBooks").firstNotNullOfOrNull { name ->
            runCatching { adapter.javaClass.getDeclaredField(name).apply { isAccessible = true } }.getOrNull()
        } ?: return null

        @Suppress("UNCHECKED_CAST")
        val currentList = (listField.get(adapter) as? List<Any>)?.toList() ?: return null

        val allItems: List<Any> = if (cacheField != null) {
            @Suppress("UNCHECKED_CAST")
            val existing = cacheField.get(adapter) as? MutableList<Any>
            if (existing == null || existing.size < currentList.size) {
                val copy = currentList.toMutableList()
                cacheField.set(adapter, copy)
                copy
            } else {
                existing
            }
        } else {
            currentList
        }

        val filtered = if (!onlyFavorites && query.isEmpty()) {
            allItems
        } else {
            allItems.filter { item ->
                val textBlob = buildString {
                    for (prop in listOf("title", "author", "id", "bookId", "isbn", "category")) {
                        runCatching {
                            val m = adapter.javaClass.classLoader
                            val getter = item.javaClass.methods.firstOrNull {
                                it.name.equals("get" + prop.replaceFirstChar { c -> c.uppercase() }, true)
                            }
                            val v = getter?.invoke(item) ?: runCatching {
                                val f = item.javaClass.getDeclaredField(prop); f.isAccessible = true; f.get(item)
                            }.getOrNull()
                            if (v != null) append(v.toString()).append(" ")
                        }
                    }
                    append(item.toString())
                }.lowercase()

                val okQ = query.isEmpty() || textBlob.contains(query)
                val okF = !onlyFavorites || (favSet.isNotEmpty() && favSet.any { fav -> textBlob.contains(fav) })
                okQ && okF
            }
        }

        return runCatching {
            val mutable = listField.get(adapter) as? MutableList<Any>
            if (mutable != null) {
                mutable.clear()
                mutable.addAll(filtered)
                adapter.notifyDataSetChanged()
                filtered.size
            } else {
                null
            }
        }.getOrNull()
    }

    fun applyBookFilter(activity: AppCompatActivity, query: String, onlyFavorites: Boolean) {
        val q = query.trim().lowercase()
        val favSet = if (onlyFavorites) getFavoriteMatchers(activity) else emptySet()
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val bar = root.findViewWithTag<View>("cepraf_bar") ?: root.findViewWithTag<View>("cepraf_bar_fav")
        bar?.tag = if (onlyFavorites) "cepraf_bar_fav" else "cepraf_bar"

        val rv = findRecyclerView(root) ?: return
        val parent = rv.parent as? ViewGroup

        val adapterCount = tryFilterAdapter(activity, rv, q, onlyFavorites, favSet)
        val visibleCount = if (adapterCount != null) {
            adapterCount
        } else {
            var c = 0
            for (i in 0 until rv.childCount) {
                val child = rv.getChildAt(i) ?: continue
                val blob = collectTexts(child).lowercase()
                val okQ = q.isEmpty() || blob.contains(q)
                val okF = !onlyFavorites || (favSet.isNotEmpty() && favSet.any { fav -> blob.contains(fav) })
                val show = okQ && okF
                child.visibility = if (show) View.VISIBLE else View.GONE
                child.layoutParams = child.layoutParams.apply {
                    height = if (show) ViewGroup.LayoutParams.WRAP_CONTENT else 0
                }
                if (show) c++
            }
            c
        }

        val emptyTag = "cepraf_empty_fav_msg"
        val existingEmpty = root.findViewWithTag<View>(emptyTag)
        if (onlyFavorites && (favSet.isEmpty() || visibleCount == 0)) {
            rv.visibility = View.GONE
            if (existingEmpty == null && parent != null) {
                val density = activity.resources.displayMetrics.density
                val tv = TextView(activity).apply {
                    tag = emptyTag
                    text = "Favori listesi boş"
                    textSize = 15f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setTextColor(android.graphics.Color.parseColor("#475569"))
                    gravity = Gravity.CENTER
                    setPadding(0, (32 * density).toInt(), 0, (32 * density).toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                val idx = parent.indexOfChild(rv).coerceAtLeast(0)
                parent.addView(tv, idx)
            } else {
                existingEmpty?.visibility = View.VISIBLE
            }
        } else {
            rv.alpha = 1f
            rv.visibility = View.VISIBLE
            existingEmpty?.visibility = View.GONE
        }
        rv.requestLayout()
    }

    private fun findEditText(v: View?): EditText? = when (v) {
        is EditText -> v
        is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { findEditText(v.getChildAt(it)) }
        else -> null
    }

    private fun findRecyclerView(v: View?): RecyclerView? = when (v) {
        is RecyclerView -> v
        is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { findRecyclerView(v.getChildAt(it)) }
        else -> null
    }

    private fun collectTexts(v: View): String = buildString {
        if (v is TextView) append(v.text).append(" ")
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) append(collectTexts(v.getChildAt(i))).append(" ")
        }
    }

    fun attachDetailFavoriteButton(activity: AppCompatActivity, bookId: String, title: String) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        if (root.findViewWithTag<View>("cepraf_detail_fav_btn") != null) return
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val isFav = isBookFavoritedNow(activity, bookId, title)
        val btn = TextView(activity).apply {
            tag = "cepraf_detail_fav_btn"
            text = if (isFav) "Favorilerden Çıkar" else "Favorilere Ekle"
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(android.graphics.Color.parseColor(if (isFav) "#475569" else "#E07A22"))
            }
            layoutParams = ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dp(16), dp(8), dp(16), dp(16))
            }
            setOnClickListener {
                FavoritesManager.toggleFavorite(activity, bookId, uid) { nowFav, _ ->
                    text = if (nowFav) "Favorilerden Çıkar" else "Favorilere Ekle"
                    background = android.graphics.drawable.GradientDrawable().apply {
                        cornerRadius = dp(12).toFloat()
                        setColor(android.graphics.Color.parseColor(if (nowFav) "#475569" else "#E07A22"))
                    }
                    saveFavoriteTitle(activity, bookId, title, nowFav)
                    val toastMsg = if (nowFav) "$title favorilere eklendi" else "$title favorilerden çıkarıldı"
                    Toast.makeText(activity, toastMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
        val first = root.getChildAt(0)
        when (first) {
            is LinearLayout -> first.addView(btn)
            is ViewGroup -> {
                val lp = android.widget.FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply { gravity = Gravity.BOTTOM }
                root.addView(btn, lp)
            }
        }
    }

}
