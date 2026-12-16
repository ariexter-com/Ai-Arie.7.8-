package com.example

import android.speech.tts.Voice as AndroidTtsVoice
import com.example.data.model.ArieVoiceProfile
import com.example.data.model.UserPreferences
import com.example.tts.ArieTtsManager
import com.example.tts.ArieTtsManager.OfflineFallbackRoute
import com.example.tts.ArieTtsManager.VoiceCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ArieTtsMaleVoiceTest {

    @Test
    fun voiceProfilesAreStrictlyMaleAnimeWithNoFemaleOrDeviceFallback() {
        val voiceNames = ArieVoiceProfile.entries.map { it.voiceName }
        assertEquals(listOf("Fenrir", "Charon", "Puck", "Orus"), voiceNames)

        ArieVoiceProfile.entries.forEach { profile ->
            val combined = "${profile.id} ${profile.labelEn} ${profile.labelId} ${profile.subtitleEn} ${profile.subtitleId}".lowercase()
            assertFalse("Unexpected female voice in $profile", "female" in combined || "wanita" in combined || "cewek" in combined)
            assertFalse("Unexpected offline device option in $profile", profile.voiceName == "device")
        }

        // Legacy stored IDs safely migrate to default anime male hero
        assertEquals(ArieVoiceProfile.FENRIR_ANIME, ArieVoiceProfile.fromId("aoede_clear"))
        assertEquals(ArieVoiceProfile.FENRIR_ANIME, ArieVoiceProfile.fromId("device_offline"))
        assertEquals(ArieVoiceProfile.FENRIR_ANIME, UserPreferences().voiceProfile)
    }

    @Test
    fun maleVoiceFilterExcludesFemaleVoicesAndPicksBestIndonesianMaleVoice() {
        val femaleHighQuality = VoiceCandidate(
            name = "id-id-x-idc-network",
            language = "id",
            quality = AndroidTtsVoice.QUALITY_VERY_HIGH,
            latency = AndroidTtsVoice.LATENCY_NORMAL,
            isNetworkConnectionRequired = false
        )
        val femaleNamed = VoiceCandidate(
            name = "id-ID-female-neural",
            language = "id",
            quality = AndroidTtsVoice.QUALITY_VERY_HIGH,
            latency = AndroidTtsVoice.LATENCY_LOW,
            isNetworkConnectionRequired = false
        )
        val maleStandard = VoiceCandidate(
            name = "id-id-x-idd-local",
            language = "id",
            quality = AndroidTtsVoice.QUALITY_HIGH,
            latency = AndroidTtsVoice.LATENCY_NORMAL,
            isNetworkConnectionRequired = false
        )
        val maleNeural = VoiceCandidate(
            name = "id-id-x-ide-studio-male",
            language = "id",
            quality = AndroidTtsVoice.QUALITY_VERY_HIGH,
            latency = AndroidTtsVoice.LATENCY_NORMAL,
            isNetworkConnectionRequired = false
        )

        val picked = ArieTtsManager.selectBestMaleVoiceCandidate(
            listOf(femaleHighQuality, femaleNamed, maleStandard, maleNeural),
            "id"
        )
        assertNotNull(picked)
        assertEquals("id-id-x-ide-studio-male", picked?.name)
        assertTrue(ArieTtsManager.isFemaleVoiceName("id-id-x-idc-network"))
        assertFalse(ArieTtsManager.isFemaleVoiceName("id-id-x-ide-studio-male"))
    }

    @Test
    fun maleVoiceFilterExcludesFemaleVoicesForEnglishAndReturnsNullIfOnlyFemaleExist() {
        val femaleEn1 = VoiceCandidate(
            name = "en-us-x-sfg-local",
            language = "en",
            quality = AndroidTtsVoice.QUALITY_VERY_HIGH,
            latency = AndroidTtsVoice.LATENCY_NORMAL,
            isNetworkConnectionRequired = false
        )
        val femaleEn2 = VoiceCandidate(
            name = "en-us-aoede-woman",
            language = "en",
            quality = AndroidTtsVoice.QUALITY_VERY_HIGH,
            latency = AndroidTtsVoice.LATENCY_NORMAL,
            isNetworkConnectionRequired = false
        )
        val maleEn = VoiceCandidate(
            name = "en-us-x-tpd-local",
            language = "en",
            quality = AndroidTtsVoice.QUALITY_HIGH,
            latency = AndroidTtsVoice.LATENCY_NORMAL,
            isNetworkConnectionRequired = false
        )

        val onlyFemaleResult = ArieTtsManager.selectBestMaleVoiceCandidate(listOf(femaleEn1, femaleEn2), "en")
        assertNull("Should never return a female voice", onlyFemaleResult)

        val mixedResult = ArieTtsManager.selectBestMaleVoiceCandidate(listOf(femaleEn1, femaleEn2, maleEn), "en")
        assertEquals("en-us-x-tpd-local", mixedResult?.name)
    }

    @Test
    fun offlineMaleFallbackClampsPitchToMaleRegister() {
        assertEquals(0.75f, ArieTtsManager.clampMaleFallbackPitch(0.50f), 0.001f)
        assertEquals(0.88f, ArieTtsManager.clampMaleFallbackPitch(0.88f), 0.001f)
        assertEquals(0.94f, ArieTtsManager.clampMaleFallbackPitch(1.40f), 0.001f)
    }

    @Test
    fun offlineFallbackRoutesWelcomeToNaturalMaleSampleAndBundledAudioExists() {
        assertEquals(
            OfflineFallbackRoute.NATURAL_MALE_SAMPLE,
            ArieTtsManager.resolveOfflineFallbackRoute(preferNaturalSample = true)
        )
        assertEquals(
            OfflineFallbackRoute.MALE_DEVICE_TTS,
            ArieTtsManager.resolveOfflineFallbackRoute(preferNaturalSample = false)
        )

        val sampleFile = listOf(
            File("src/main/res/raw/arie_voice_sample.mp3"),
            File("app/src/main/res/raw/arie_voice_sample.mp3")
        ).firstOrNull { it.exists() }

        assertNotNull("Bundled natural male audio resource arie_voice_sample.mp3 must exist", sampleFile)
        assertTrue("Bundled natural male audio must be > 10 KB", (sampleFile?.length() ?: 0L) > 10_000L)
    }
}
