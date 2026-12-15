package com.example.tempo.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import com.example.tempo.domain.AppState

val Context.tempoDataStore: DataStore<AppState?> by dataStore(
    fileName = "tempo_state.json",
    serializer = AppStateSerializer,
)
