package com.melendez.caelum

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.melendez.caelum.data.AppDatabase
import com.melendez.caelum.data.entity.Settings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {

    @Test
    fun settingsRoundTrip() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .build()
        try {
            val settingsDao = database.settingsDao()
            settingsDao.updateSettings(Settings(identity = 2, region = "Beijing"))

            val loaded = settingsDao.getSettingsSync()

            assertNotNull(loaded)
            assertEquals(2, loaded?.identity)
            assertEquals("Beijing", loaded?.region)
        } finally {
            database.close()
        }
    }
}
