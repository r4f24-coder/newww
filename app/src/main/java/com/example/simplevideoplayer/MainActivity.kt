package com.example.simplevideoplayer

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView

class MainActivity : Activity() {

    private data class Video(val uri: Uri, val title: String, val durationMs: Long)

    private val videos = mutableListOf<Video>()

    private val permission: String
        get() = if (Build.VERSION.SDK_INT >= 33)
            Manifest.permission.READ_MEDIA_VIDEO
        else
            Manifest.permission.READ_EXTERNAL_STORAGE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            loadVideos()
        } else {
            requestPermissions(arrayOf(permission), 1)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            loadVideos()
        } else {
            findViewById<TextView>(R.id.empty).apply {
                text = "Izin akses video diperlukan untuk menampilkan daftar video"
                visibility = View.VISIBLE
            }
        }
    }

    private fun loadVideos() {
        videos.clear()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION
        )
        contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection, null, null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            while (c.moveToNext()) {
                val uri = ContentUris.withAppendedId(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI, c.getLong(idCol)
                )
                videos += Video(uri, c.getString(nameCol) ?: "Video", c.getLong(durCol))
            }
        }

        val list = findViewById<ListView>(R.id.list)
        val empty = findViewById<TextView>(R.id.empty)
        empty.visibility = if (videos.isEmpty()) View.VISIBLE else View.GONE

        list.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_2,
            android.R.id.text1,
            videos.map { it.title }
        ).also { /* subtitle diisi di bawah */ }.let { base ->
            object : ArrayAdapter<String>(
                this, android.R.layout.simple_list_item_2, android.R.id.text1,
                videos.map { it.title }
            ) {
                override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                    val v = super.getView(position, convertView, parent)
                    v.findViewById<TextView>(android.R.id.text2).text = format(videos[position].durationMs)
                    return v
                }
            }
        }

        list.setOnItemClickListener { _, _, position, _ ->
            startActivity(
                Intent(this, PlayerActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = videos[position].uri
                }
            )
        }
    }

    private fun format(ms: Long): String {
        val s = ms / 1000
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
    }
}
