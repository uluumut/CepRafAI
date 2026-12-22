package com.cepraf.ai.data

import android.content.Context
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object FavoritesManager {
    private const val PREFS_NAME = "cepraf_favorites_prefs"
    private const val KEY_IDS = "favorite_book_ids"

    fun getLocalFavorites(context: Context): MutableSet<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    fun syncFromFirestore(context: Context, uid: String?, onDone: (Set<String>) -> Unit = {}) {
        if (uid.isNullOrBlank()) {
            onDone(getLocalFavorites(context))
            return
        }
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                val raw = doc.get("favorites") as? List<*>
                val ids = raw?.filterIsInstance<String>()?.toSet() ?: emptySet()
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putStringSet(KEY_IDS, ids)
                    .apply()
                onDone(ids)
            }
            .addOnFailureListener {
                onDone(getLocalFavorites(context))
            }
    }

    fun toggleFavorite(
        context: Context,
        uid: String?,
        bookId: String,
        onResult: (isFavoriteNow: Boolean, allFavorites: Set<String>) -> Unit
    ) {
        val current = getLocalFavorites(context)
        val add = if (current.contains(bookId)) {
            current.remove(bookId)
            false
        } else {
            current.add(bookId)
            true
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_IDS, current)
            .apply()

        if (!uid.isNullOrBlank()) {
            val userRef = FirebaseFirestore.getInstance().collection("users").document(uid)
            val updateOp = if (add) {
                FieldValue.arrayUnion(bookId)
            } else {
                FieldValue.arrayRemove(bookId)
            }
            userRef.update("favorites", updateOp)
                .addOnFailureListener {
                    userRef.set(mapOf("favorites" to current.toList()), com.google.firebase.firestore.SetOptions.merge())
                }
        }

        onResult(add, current)
    }
}