
package com.figvideo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null
    private lateinit var videoList: LinearLayout
    private lateinit var playerView: PlayerView
    private lateinit var status: TextView

    private val permissionCode = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = android.graphics.Color.rgb(16, 17, 20)
        window.navigationBarColor = android.graphics.Color.rgb(16, 17, 20)

        createInterface()
        checkPermission()
    }

    private fun createInterface() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.rgb(16, 17, 20))
            setPadding(16, 20, 16, 12)
        }

        val title = TextView(this).apply {
            text = "FIG Video"
            textSize = 27f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(0, 0, 0, 12)
        }

        val subtitle = TextView(this).apply {
            text = "Your personal video library"
            textSize = 14f
            setTextColor(android.graphics.Color.LTGRAY)
        }

        playerView = PlayerView(this).apply {
            useController = true
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        val playerParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            220
        )
        playerParams.bottomMargin = 16

        val browseButton = Button(this).apply {
            text = "Browse Files"
            setOnClickListener {
                openFileBrowser()
            }
        }

        status = TextView(this).apply {
            text = "Your videos"
            textSize = 18f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(0, 16, 0, 12)
        }

        videoList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scrollView = ScrollView(this).apply {
            addView(videoList)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(playerView, playerParams)
        root.addView(browseButton)
        root.addView(status)

        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun checkPermission() {

        if (Build.VERSION.SDK_INT >= 23 &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                permissionCode
            )
        } else {
            loadVideos()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == permissionCode &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            loadVideos()
        } else {
            status.text = "Gallery access not granted. Use Browse Files."
        }
    }

    private fun loadVideos() {

        videoList.removeAllViews()

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION
        )

        try {
            val cursor: Cursor? = contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )

            var count = 0

            cursor?.use {
                while (it.moveToNext()) {

                    val id = it.getLong(0)
                    val name = it.getString(1) ?: "Video"
                    val duration = it.getLong(2)

                    val uri = Uri.withAppendedPath(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id.toString()
                    )

                    addVideo(name, duration, uri)
                    count++
                }
            }

            status.text = if (count == 0) {
                "No videos found. Try Browse Files."
            } else {
                "Your videos ($count)"
            }

        } catch (e: Exception) {
            status.text = "Unable to load videos. Try Browse Files."
        }
    }

    private fun addVideo(
        name: String,
        duration: Long,
        uri: Uri
    ) {

        val item = TextView(this).apply {
            text = "▶  $name\n      ${formatDuration(duration)}"
            textSize = 15f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(14, 18, 14, 18)
            setBackgroundColor(android.graphics.Color.rgb(30, 32, 37))

            setOnClickListener {
                playVideo(uri)
            }
        }

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        params.bottomMargin = 8
        videoList.addView(item, params)
    }

    private fun formatDuration(milliseconds: Long): String {
        val totalSeconds = milliseconds / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60

        return String.format("%02d:%02d", minutes, seconds)
    }

    private fun openFileBrowser() {

        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
        }

        startActivityForResult(intent, 200)
    }

    @Deprecated("Using legacy activity result for Android compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 200 &&
            resultCode == RESULT_OK &&
            data?.data != null
        ) {
            playVideo(data.data!!)
        }
    }

    private fun playVideo(uri: Uri) {

        try {
            player?.release()

            player = ExoPlayer.Builder(this).build().also {
                playerView.player = it
                it.setMediaItem(MediaItem.fromUri(uri))
                it.prepare()
                it.play()
            }

        } catch (e: Exception) {
            status.text = "Unable to play this video."
        }
    }

    override fun onStop() {
        super.onStop()
        playerView.player = null
        player?.release()
        player = null
    }
}
