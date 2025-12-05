package com.example.gproject.ui.notification

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.gproject.data.NotificationItem
import com.google.firebase.Firebase
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore

class NotificationViewModel : ViewModel() {

    private val _notifications = MutableLiveData<List<NotificationItem>>()
    val notifications: LiveData<List<NotificationItem>> = _notifications

    private val db = Firebase.firestore

    // TODO: 실제 앱에서는 SharedPreferences 등에서 저장된 ID를 사용해야 함
    private val fridgeId = "fridge_id"

    fun loadNotifications() {
        db.collection("fridges").document(fridgeId)
            .collection("notifications")
            .orderBy("timestamp", Query.Direction.DESCENDING) // 최신순 정렬
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val list = snapshot.documents.map { doc ->
                        // 문서 데이터를 객체로 변환
                        val item = doc.toObject(NotificationItem::class.java)
                        // ID는 문서 ID를 사용 (복사)
                        item?.copy(id = doc.id) ?: NotificationItem()
                    }
                    _notifications.value = list
                }
            }
    }
}