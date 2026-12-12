package com.akabli.chargex

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MyAnimationsActivity : Activity() {
    private val builtInHint = "GIF, animated WebP, and MP4 files are stored privately on this phone."
    private lateinit var list: LinearLayout
    private val pickerCode = 701

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(24))
            setBackgroundColor(Color.rgb(7, 11, 25))
        }
        root.addView(TextView(this).apply {
            text = "MY ANIMATIONS"
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Your personal offline animation library"
            textSize = 13f
            setTextColor(Color.rgb(137, 166, 203))
            setPadding(0, dp(5), 0, dp(18))
        })
        val importButton = Button(this).apply {
            text = "+   IMPORT FROM PHONE"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(25, 119, 225))
            setOnClickListener { openPicker() }
        }
        root.addView(importButton, LinearLayout.LayoutParams(-1, dp(52)))
        root.addView(TextView(this).apply {
            text = builtInHint
            textSize = 11f
            setTextColor(Color.rgb(119, 145, 178))
            setPadding(dp(2), dp(10), dp(2), dp(16))
        })
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val back = Button(this).apply {
            text = "BACK"
            isAllCaps = false
            setOnClickListener { finish() }
        }
        root.addView(back)
        setContentView(root)
        refreshList()
    }

    private fun openPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/gif", "image/webp", "video/mp4"))
        }
        startActivityForResult(intent, pickerCode)
    }

    @Deprecated("Handled for compatibility with the current Android project setup")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickerCode || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            val item = CustomAnimationStore.addFromUri(this, uri)
            Toast.makeText(this, "Added: " + item.name, Toast.LENGTH_SHORT).show()
            refreshList()
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "Could not import this file.", Toast.LENGTH_LONG).show()
        }
    }

    private fun refreshList() {
        list.removeAllViews()
        val items = CustomAnimationStore.all(this)
        if (items.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "Your library is empty. Import your first animation above."
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(151, 171, 199))
                setPadding(dp(18), dp(38), dp(18), dp(38))
            })
            return
        }
        val favorite = getSharedPreferences("chargex", MODE_PRIVATE).getString("favorite", "Dancing Potato")
        items.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(17, 26, 47)); cornerRadius = dp(15).toFloat()
                }
            }
            val title = TextView(this).apply {
                text = item.name + if (favorite == "custom:" + item.id) "   ★ FAVORITE" else ""
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            }
            val type = TextView(this).apply {
                text = if (item.isVideo) "MP4 VIDEO" else item.mimeType.uppercase().removePrefix("IMAGE/")
                textSize = 10f
                setTextColor(Color.rgb(91, 177, 245))
                setPadding(0, dp(4), 0, dp(9))
            }
            card.addView(title); card.addView(type)
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            actions.addView(actionButton("PREVIEW") {
                startActivity(Intent(this@MyAnimationsActivity, CustomAnimationPreviewActivity::class.java)
                    .putExtra("animation_id", item.id))
            })
            actions.addView(actionButton("FAVORITE") {
                getSharedPreferences("chargex", MODE_PRIVATE).edit()
                    .putString("favorite", "custom:" + item.id).apply()
                Toast.makeText(this@MyAnimationsActivity, "Favorite animation updated", Toast.LENGTH_SHORT).show()
                refreshList()
            })
            actions.addView(actionButton("MORE") { showMore(item) })
            card.addView(actions)
            val params = LinearLayout.LayoutParams(-1, -2)
            params.bottomMargin = dp(11)
            list.addView(card, params)
        }
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 9f
        isAllCaps = false
        setPadding(dp(3), 0, dp(3), 0)
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply {
            marginEnd = dp(5)
        }
    }

    private fun showMore(item: CustomAnimation) {
        AlertDialog.Builder(this)
            .setTitle(item.name)
            .setItems(arrayOf("Rename", "Delete")) { _, which ->
                if (which == 0) rename(item) else confirmDelete(item)
            }.show()
    }

    private fun rename(item: CustomAnimation) {
        val field = EditText(this).apply { setText(item.name); setSingleLine(true) }
        AlertDialog.Builder(this).setTitle("Rename animation").setView(field)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                CustomAnimationStore.rename(this, item, field.text.toString())
                refreshList()
            }.show()
    }

    private fun confirmDelete(item: CustomAnimation) {
        AlertDialog.Builder(this).setTitle("Delete animation?")
            .setMessage("This removes the imported copy from ChargeX.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                CustomAnimationStore.delete(this, item)
                refreshList()
            }.show()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

class CustomAnimationPreviewActivity : Activity() {
    private var player: View? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra("animation_id")
        val item = CustomAnimationStore.all(this).firstOrNull { it.id == id }
        if (item == null) { finish(); return }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(18, 18, 18, 18)
            setBackgroundColor(Color.rgb(5, 9, 25))
        }
        root.addView(TextView(this).apply {
            text = item.name
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        val previewPlayer = CustomAnimationPlayer.create(this, item)
        player = previewPlayer
        root.addView(previewPlayer, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "CLOSE PREVIEW"
            isAllCaps = false
            setOnClickListener { finish() }
        })
        setContentView(root)
    }
    override fun onDestroy() {
        CustomAnimationPlayer.stop(player)
        player = null
        super.onDestroy()
    }
}
