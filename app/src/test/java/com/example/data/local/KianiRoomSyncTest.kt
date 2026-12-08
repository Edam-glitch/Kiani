package com.example.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.sync.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
class KianiRoomSyncTest {
    private val vault=object:SyncVault {
        private val key=SecretKeySpec(ByteArray(32){1},"AES")
        override fun seal(localId:String,plaintext:String)=SyncCrypto.seal(key,localId,plaintext)
        override fun open(localId:String,ciphertext:String)=SyncCrypto.open(key,localId,ciphertext)
    }
    private fun db()=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),KianiDatabase::class.java).build()
    @Test fun encryptedSnapshotRestoresAccountWithoutWalletOrCrossAccountOverwrite()=runBlocking {
        val first=db();val second=db()
        try {
            val repo=KianiEducationRepository(first)
            val id=repo.register("Estudiante","autodidacta");repo.addTopics(id,"Matematicas")
            val s=KianiRoomSyncStore(first,vault);val kit=RecoveryKit.create()
            val b=SyncBinding(kit.accountId,SyncCrypto.random(),kit.dataKey,1)
            s.saveBinding(id,b);s.saveWallet(id,JSONObject().put("balance",500))
            val raw=s.snapshot(id)
            assertFalse(raw.contains(kit.dataKey));assertFalse(raw.contains("sync_meta"))
            val envelope=SyncCrypto.snapshotSeal(kit.dataKey,kit.accountId,1,raw)
            assertEquals(raw,SyncCrypto.snapshotOpen(kit.dataKey,kit.accountId,1,envelope))
            assertTrue(runCatching { SyncCrypto.snapshotOpen(kit.dataKey,kit.accountId,2,envelope) }.isFailure)
            val target=KianiRoomSyncStore(second,vault)
            val other=KianiEducationRepository(second).register("Otra persona","primaria")
            assertEquals(id,target.restore(raw,b))
            assertEquals(id,target.activeId())
            assertNotNull(second.records().get(other,"profile","student"))
            assertNull(target.wallet(id))
            assertEquals(raw,target.snapshot(id))
            assertEquals(1,KianiEducationRepository(second).learning(id).first.size)
            KianiEducationRepository(second).updateSettings(id,"Nuevo apodo","autodidacta",2,3.0)
            assertTrue(runCatching { target.restore(raw,b) }.exceptionOrNull() is SyncConflict)
            assertEquals("Nuevo apodo",KianiEducationRepository(second).dashboard(id).first.nickname)
            assertEquals(kit,RecoveryKit.parse(kit.encode()))
        } finally {first.close();second.close()}
    }
    @Test fun purchaseOperationSurvivesStoreRecreation()=runBlocking {
        val db=db()
        try {
            val id=KianiEducationRepository(db).register("Estudiante","primaria")
            val s=KianiRoomSyncStore(db,vault);val op=s.pending(id,"buy","fruta_lulo")
            val reopened=KianiRoomSyncStore(db,vault)
            assertEquals(op,reopened.pending(id,"buy","fruta_lulo"))
            reopened.finish(id,"buy","fruta_lulo",op)
            assertNotEquals(op,reopened.pending(id,"buy","fruta_lulo"))
        } finally {db.close()}
    }
}
