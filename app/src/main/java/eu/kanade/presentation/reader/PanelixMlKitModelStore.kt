package eu.kanade.presentation.reader

import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Explicit operations on app-local ML Kit language models, not comic images or translations. */
internal class PanelixMlKitModelStore : PanelixModelStore {
    private val manager = RemoteModelManager.getInstance()

    override suspend fun downloaded(): Set<String> = withContext(Dispatchers.IO) {
        Tasks.await(manager.getDownloadedModels(TranslateRemoteModel::class.java))
            .map { it.language }
            .toSet()
    }

    override suspend fun download(language: String) = withContext(Dispatchers.IO) {
        val model = TranslateRemoteModel.Builder(language).build()
        val conditions = DownloadConditions.Builder().requireWifi().build()
        Tasks.await(manager.download(model, conditions))
        Unit
    }

    override suspend fun delete(language: String) = withContext(Dispatchers.IO) {
        Tasks.await(manager.deleteDownloadedModel(TranslateRemoteModel.Builder(language).build()))
        Unit
    }
}
