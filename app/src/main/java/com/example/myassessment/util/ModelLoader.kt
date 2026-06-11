package com.example.myassessment.util

import android.content.Context
import android.util.Log
import org.vosk.Model
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ModelLoader {
    private var model: Model? = null
    private const val TAG = "ModelLoader"
    private const val ASSET_SOURCE = "vosk-model"
    private const val TARGET_DIR_NAME = "vosk_model_unpacked"

    suspend fun loadModel(context: Context): Model = withContext(Dispatchers.IO) {
        if (model != null) return@withContext model!!

        val targetDir = File(context.filesDir, TARGET_DIR_NAME)
        
        // Step 1: Unpack if necessary
        if (!targetDir.exists() || targetDir.listFiles().isNullOrEmpty()) {
            Log.d(TAG, "Unpacking model from assets...")
            targetDir.deleteRecursively()
            targetDir.mkdirs()
            unpackAssets(context, ASSET_SOURCE, targetDir)
        }

        // Step 2: Find the actual model root (where 'am' and 'conf' live)
        val actualModelRoot = findModelRoot(targetDir)
            ?: throw IOException("Invalid Vosk model structure. No 'am' or 'conf' found in assets/$ASSET_SOURCE")

        // Step 3: Satisfy Vosk JNI by ensuring a 'uuid' file exists in the root
        ensureUuidFile(actualModelRoot)

        Log.d(TAG, "Loading Vosk Model from: ${actualModelRoot.absolutePath}")
        
        return@withContext try {
            val loadedModel = Model(actualModelRoot.absolutePath)
            this@ModelLoader.model = loadedModel
            loadedModel
        } catch (e: Exception) {
            Log.e(TAG, "Vosk JNI failed to load model", e)
            throw e
        }
    }

    /**
     * Recursively copies files from assets to internal storage.
     */
    private fun unpackAssets(context: Context, assetPath: String, targetDir: File) {
        val assetManager = context.assets
        val assets = assetManager.list(assetPath) ?: return

        if (assets.isEmpty()) {
            // It's a file
            copyAssetFile(context, assetPath, targetDir)
        } else {
            // It's a directory
            if (!targetDir.exists()) targetDir.mkdirs()
            for (asset in assets) {
                val subAssetPath = if (assetPath.isEmpty()) asset else "$assetPath/$asset"
                unpackAssets(context, subAssetPath, File(targetDir, asset))
            }
        }
    }

    private fun copyAssetFile(context: Context, assetPath: String, targetFile: File) {
        try {
            context.assets.open(assetPath).use { inputStream ->
                FileOutputStream(targetFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to copy asset: $assetPath", e)
        }
    }

    /**
     * Searches for the directory containing 'am' or 'conf'.
     */
    private fun findModelRoot(dir: File): File? {
        if (!dir.isDirectory) return null
        val children = dir.listFiles() ?: return null
        
        val hasAm = children.any { it.isDirectory && it.name == "am" }
        val hasConf = children.any { it.isDirectory && it.name == "conf" }
        
        if (hasAm || hasConf) return dir

        for (child in children) {
            if (child.isDirectory) {
                val found = findModelRoot(child)
                if (found != null) return found
            }
        }
        return null
    }

    /**
     * Ensures a 'uuid' file exists to satisfy some Vosk engine versions.
     */
    private fun ensureUuidFile(modelRoot: File) {
        val uuidFile = File(modelRoot, "uuid")
        val versionFile = File(modelRoot, "version")
        
        if (!uuidFile.exists() && !versionFile.exists()) {
            Log.d(TAG, "Creating dummy uuid file in ${modelRoot.absolutePath}")
            try {
                uuidFile.writeText(UUID.randomUUID().toString())
            } catch (e: IOException) {
                Log.e(TAG, "Failed to create dummy uuid file", e)
            }
        }
    }
}
