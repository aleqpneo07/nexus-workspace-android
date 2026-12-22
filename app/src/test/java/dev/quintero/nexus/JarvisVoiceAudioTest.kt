package dev.quintero.nexus

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import dev.quintero.nexus.core.audio.JarvisAudioCue
import dev.quintero.nexus.core.audio.JarvisVoiceEngine
import dev.quintero.nexus.core.audio.VoiceCandidateInfo
import dev.quintero.nexus.core.crypto.NexusAppSecurityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class JarvisVoiceAudioTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun securityManager_persistsJarvisVoiceAndAudioFlags() {
        val mgr = NexusAppSecurityManager.getInstance(context)

        mgr.setJarvisVoiceEnabled(false)
        mgr.setJarvisHudSfxEnabled(false)
        mgr.setJarvisRespectSilentMode(false)

        assertFalse(mgr.currentConfig.jarvisVoiceEnabled)
        assertFalse(mgr.currentConfig.jarvisHudSfxEnabled)
        assertFalse(mgr.currentConfig.jarvisRespectSilentMode)

        mgr.setJarvisVoiceEnabled(true)
        mgr.setJarvisHudSfxEnabled(true)
        mgr.setJarvisRespectSilentMode(true)
        mgr.setPreferredTtsVoiceName("es-es-x-eef-local")

        assertTrue(mgr.currentConfig.jarvisVoiceEnabled)
        assertTrue(mgr.currentConfig.jarvisHudSfxEnabled)
        assertTrue(mgr.currentConfig.jarvisRespectSilentMode)
        assertEquals("es-es-x-eef-local", mgr.currentConfig.preferredTtsVoiceName)

        mgr.setPreferredTtsVoiceName("")
        assertEquals("", mgr.currentConfig.preferredTtsVoiceName)
    }

    @Test
    fun voiceSelector_prefersCastilianSpanishMaleOfflineVoice() {
        val candidates = listOf(
            VoiceCandidateInfo("es-us-x-sfb-local", "es", "US", isNetworkRequired = false, quality = 400),
            VoiceCandidateInfo("es-es-x-eea-local", "es", "ES", isNetworkRequired = false, quality = 400),
            VoiceCandidateInfo("es-es-x-eee-local", "es", "ES", isNetworkRequired = false, quality = 400),
            VoiceCandidateInfo("es-es-x-eef-network", "es", "ES", isNetworkRequired = true, quality = 500),
            VoiceCandidateInfo("es-es-x-eef-local", "es", "ES", isNetworkRequired = false, quality = 400),
            VoiceCandidateInfo("en-gb-x-rjs-local", "en", "GB", isNetworkRequired = false, quality = 400)
        )

        val autoPick = JarvisVoiceEngine.selectBestCastilianMaleVoiceName(candidates)
        assertEquals("es-es-x-eef-local", autoPick)

        val explicitPick = JarvisVoiceEngine.selectBestCastilianMaleVoiceName(
            candidates = candidates,
            preferredName = "es-es-x-eee-local"
        )
        assertEquals("es-es-x-eee-local", explicitPick)
    }

    @Test
    fun voiceEngine_respectsRingerSilentModeWhenConfigured() {
        // Disabled voice never plays
        assertFalse(JarvisVoiceEngine.shouldPlayForRingerMode(false, false, AudioManager.RINGER_MODE_NORMAL))
        assertFalse(JarvisVoiceEngine.shouldPlayForRingerMode(false, true, AudioManager.RINGER_MODE_NORMAL))

        // Respect silent mode ON: plays only in NORMAL ringer mode
        assertTrue(JarvisVoiceEngine.shouldPlayForRingerMode(true, true, AudioManager.RINGER_MODE_NORMAL))
        assertFalse(JarvisVoiceEngine.shouldPlayForRingerMode(true, true, AudioManager.RINGER_MODE_VIBRATE))
        assertFalse(JarvisVoiceEngine.shouldPlayForRingerMode(true, true, AudioManager.RINGER_MODE_SILENT))

        // Respect silent mode OFF: plays in any ringer mode when voice is enabled
        assertTrue(JarvisVoiceEngine.shouldPlayForRingerMode(true, false, AudioManager.RINGER_MODE_VIBRATE))
        assertTrue(JarvisVoiceEngine.shouldPlayForRingerMode(true, false, AudioManager.RINGER_MODE_SILENT))
    }

    @Test
    fun voiceEngine_buildsNaturalSpanishDailyBriefing() {
        val speech = JarvisVoiceEngine.buildDailyBriefingSpeech(
            cityName = "Huelva",
            tempC = 21.6,
            conditionLabel = "Despejado",
            classOrTasksSummary = "Próxima clase: Redes a las 17:00",
            workoutSummary = "Entreno planificado: Push A",
            habitsDone = 2,
            habitsTotal = 3
        )
        assertTrue(speech.contains("Resumen del día, jefe."))
        assertTrue(speech.contains("En Huelva hay 22 grados, despejado."))
        assertTrue(speech.contains("Próxima clase: Redes a las 17:00."))
        assertTrue(speech.contains("Entreno planificado: Push A."))
        assertTrue(speech.contains("Llevas 2 de 3 hábitos completados."))

        val offlineSpeech = JarvisVoiceEngine.buildDailyBriefingSpeech(
            cityName = "Huelva",
            tempC = null,
            conditionLabel = "",
            classOrTasksSummary = "",
            workoutSummary = "",
            habitsDone = 0,
            habitsTotal = 0
        )
        assertTrue(offlineSpeech.contains("Clima de Huelva listo para actualizar."))
    }

    @Test
    fun rawVoiceAssets_allEightOggResourcesExistAndAreNonEmpty() {
        val resIds = JarvisAudioCue.entries.map { it.rawResId } + listOf(R.raw.jarvis_key_tick)
        assertEquals(8, resIds.size)
        resIds.forEach { resId ->
            context.resources.openRawResource(resId).use { input ->
                val bytes = input.readBytes()
                assertTrue("Raw resource $resId must be non-empty", bytes.isNotEmpty())
                // OGG magic header check: "OggS"
                assertEquals('O'.code.toByte(), bytes[0])
                assertEquals('g'.code.toByte(), bytes[1])
                assertEquals('g'.code.toByte(), bytes[2])
                assertEquals('S'.code.toByte(), bytes[3])
            }
        }
    }
}
