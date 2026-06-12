package dev.poliakov.arbitrage.app.data.dataSource.impl

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import dev.poliakov.arbitrage.app.data.dataSource.SharedCacheDataSource
import dev.poliakov.arbitrage.app.data.dataSource.models.sharedData.SharedFundingHistory
import kotlinx.coroutines.tasks.await

class SharedCacheDataSourceImpl : SharedCacheDataSource {

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    private val fundingHistoryCollection: CollectionReference
        get() = db.collection("cache/funding_history")

    override suspend fun getFundingHistoryList(): List<SharedFundingHistory> {
        val snapshot = fundingHistoryCollection.get().await()

        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(SharedFundingHistory::class.java)
        }
    }

    override suspend fun uploadFundingHistoryList(list: List<SharedFundingHistory>) {
        if (list.isEmpty()) return
        val chunkSize = 200

        list.chunked(chunkSize).forEach { chunk ->
            val batch = db.batch()

            chunk.forEach { item ->
                val docId = "${item.exchangeName!!.name}_${item.token}"
                val docRef = fundingHistoryCollection.document(docId)
                batch.set(docRef, item)
            }

            batch.commit().await()
        }
    }
}
