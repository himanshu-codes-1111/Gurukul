package com.example.gurukul

import android.app.ProgressDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.*

class AddVideoActivity : AppCompatActivity() {

    private lateinit var titleInput: TextInputEditText
    private lateinit var descriptionInput: TextInputEditText
    private lateinit var uploadThumbnailTv: TextView
    private lateinit var uploadVideoTv: TextView
    private lateinit var thumbnailImageView: ImageView
    private lateinit var videoPlayerView: PlayerView
    private lateinit var addVideoBtn: MaterialButton

    private var thumbnailUri: Uri? = null
    private var videoUri: Uri? = null
    private var exoPlayer: ExoPlayer? = null

    private lateinit var progressDialog: ProgressDialog
    private val storageRef = FirebaseStorage.getInstance().reference
    private val firestore = FirebaseFirestore.getInstance()

    private var courseId: String = "dummyCourseId"

    companion object {
        private const val THUMBNAIL_REQUEST_CODE = 100
        private const val VIDEO_REQUEST_CODE = 200
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_video)

        titleInput = findViewById(R.id.titleInput)
        descriptionInput = findViewById(R.id.descriptionInput)
        uploadThumbnailTv = findViewById(R.id.uploadThumbnailTv)
        uploadVideoTv = findViewById(R.id.uploadVideoTv)
        thumbnailImageView = findViewById(R.id.thumbnailImageView)
        videoPlayerView = findViewById(R.id.videoPlayerView)
        addVideoBtn = findViewById(R.id.addVideoBtn)

        progressDialog = ProgressDialog(this)

        courseId = intent.getStringExtra("courseId") ?: "dummyCourseId"

        uploadThumbnailTv.setOnClickListener { pickImage() }
        uploadVideoTv.setOnClickListener { pickVideo() }
        addVideoBtn.setOnClickListener {
            if (validateInputs()) {
                uploadData()
            }
        }
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
        startActivityForResult(intent, THUMBNAIL_REQUEST_CODE)
    }

    private fun pickVideo() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "video/*" }
        startActivityForResult(intent, VIDEO_REQUEST_CODE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode == RESULT_OK && data != null) {
            when (requestCode) {
                THUMBNAIL_REQUEST_CODE -> {
                    thumbnailUri = data.data
                    thumbnailImageView.setImageURI(thumbnailUri)
                    thumbnailImageView.visibility = View.VISIBLE
                    uploadThumbnailTv.text = "Re-upload Thumbnail"
                }
                VIDEO_REQUEST_CODE -> {
                    videoUri = data.data
                    videoUri?.let { setupExoPlayer(it) }
                    videoPlayerView.visibility = View.VISIBLE
                    uploadVideoTv.text = "Re-upload Video"
                }
            }
        }
    }

    private fun setupExoPlayer(uri: Uri) {
        exoPlayer?.release()
        exoPlayer = ExoPlayer.Builder(this).build().also {
            videoPlayerView.player = it
            val mediaItem = MediaItem.fromUri(uri)
            it.setMediaItem(mediaItem)
            it.prepare()
            it.pause()
        }
    }

    private fun validateInputs(): Boolean {
        val title = titleInput.text.toString().trim()
        val desc = descriptionInput.text.toString().trim()

        if (title.isEmpty() || desc.isEmpty()) {
            Toast.makeText(this, "Title and Description are required", Toast.LENGTH_SHORT).show()
            return false
        }

        if (thumbnailUri == null || videoUri == null) {
            Toast.makeText(this, "Please upload both thumbnail and video", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!contentResolver.getType(videoUri!!)!!.startsWith("video/")) {
            Toast.makeText(this, "Invalid video format", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    private fun uploadData() {
        progressDialog.setMessage("Uploading...")
        progressDialog.show()

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            progressDialog.dismiss()
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val ownerId = user.uid
        val videoId = UUID.randomUUID().toString()

        val thumbRef = storageRef.child("thumbnails/$videoId.jpg")
        thumbnailUri?.let { thumbUri ->
            thumbRef.putFile(thumbUri)
                .addOnSuccessListener {
                    thumbRef.downloadUrl.addOnSuccessListener { downloadThumbUri ->

                        val videoRef = storageRef.child("videos/$videoId.mp4")
                        videoUri?.let { vidUri ->
                            videoRef.putFile(vidUri).addOnSuccessListener {
                                videoRef.downloadUrl.addOnSuccessListener { downloadVideoUri ->

                                    val videoData = hashMapOf(
                                        "videoId" to videoId,
                                        "title" to titleInput.text.toString().trim(),
                                        "description" to descriptionInput.text.toString().trim(),
                                        "thumbnailUrl" to downloadThumbUri.toString(),
                                        "videoUrl" to downloadVideoUri.toString(),
                                        "ownerId" to ownerId,
                                        "courseId" to courseId,
                                        "timestamp" to System.currentTimeMillis()
                                    )

                                    firestore.collection("videos")
                                        .document(videoId)
                                        .set(videoData)
                                        .addOnSuccessListener {
                                            progressDialog.dismiss()
                                            Toast.makeText(this, "Video uploaded successfully", Toast.LENGTH_SHORT).show()
                                            finish()
                                        }
                                        .addOnFailureListener {
                                            progressDialog.dismiss()
                                            Toast.makeText(this, "Failed to save video info", Toast.LENGTH_SHORT).show()
                                        }

                                }.addOnFailureListener {
                                    progressDialog.dismiss()
                                    Toast.makeText(this, "Failed to upload video", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }.addOnFailureListener {
                        progressDialog.dismiss()
                        Toast.makeText(this, "Failed to upload thumbnail", Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }

    override fun onDestroy() {
        exoPlayer?.release()
        super.onDestroy()
    }
}
