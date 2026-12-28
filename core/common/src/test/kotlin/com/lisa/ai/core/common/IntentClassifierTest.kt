package com.lisa.ai.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntentClassifierTest {

    @Test
    fun detectsGirlfriendModeForHindiAndOdia() {
        assertEquals(
            PersonalityMode.GIRLFRIEND,
            IntentClassifier.detectMode("Aaj bahut sad feel ho raha hai jaan", PersonalityMode.ASSISTANT, true)
        )
        assertEquals(
            PersonalityMode.GIRLFRIEND,
            IntentClassifier.detectMode("Kemiti acha, miss you", PersonalityMode.JARVIS, true)
        )
    }

    @Test
    fun detectsJarvisModeAndExtractsYouTubeMusic() {
        val text = "Moon, Arijit Singh ka gana chalao"
        assertEquals(PersonalityMode.JARVIS, IntentClassifier.detectMode(text, PersonalityMode.GIRLFRIEND, true))
        val action = IntentClassifier.extractAction(text)
        assertTrue(action is AppActionProposal.SearchYouTube)
        val yt = action as AppActionProposal.SearchYouTube
        assertEquals("arijit singh", yt.query)
    }

    @Test
    fun respectsAutoSwitchOff() {
        assertEquals(
            PersonalityMode.GIRLFRIEND,
            IntentClassifier.detectMode("Open YouTube and volume up", PersonalityMode.GIRLFRIEND, false)
        )
    }

    @Test
    fun extractsSafeConfirmationActions() {
        val wa = IntentClassifier.extractAction("WhatsApp message to Rahul saying I am coming")
        assertNotNull(wa)
        assertTrue(wa is AppActionProposal.DraftWhatsApp)
        assertTrue(wa!!.requiresConfirmation)

        val email = IntentClassifier.extractAction("Send email to test@example.com saying Hello team")
        assertTrue(email is AppActionProposal.DraftEmail)
        assertTrue(email!!.requiresConfirmation)

        val screen = IntentClassifier.extractAction("Read screen")
        assertTrue(screen is AppActionProposal.ReadScreen)
        assertTrue(screen!!.requiresConfirmation)
    }

    @Test
    fun extractsOpenAppAndControls() {
        val open = IntentClassifier.extractAction("Open WhatsApp")
        assertTrue(open is AppActionProposal.OpenApp)
        assertEquals("com.whatsapp", (open as AppActionProposal.OpenApp).packageHint)
        assertFalse(open.requiresConfirmation)

        val vol = IntentClassifier.extractAction("awaz badhao")
        assertEquals(AppActionProposal.AdjustVolume(VolumeDirection.UP), vol)

        val next = IntentClassifier.extractAction("Moon, next song")
        assertEquals(AppActionProposal.MediaControl(MediaCommand.NEXT), next)

        val stop = IntentClassifier.extractAction("Moon, music band karo")
        assertEquals(AppActionProposal.MediaControl(MediaCommand.STOP), stop)
    }

    @Test
    fun extractsNotesAndReminders() {
        val note = IntentClassifier.extractAction("Save note: Buy groceries tomorrow")
        assertTrue(note is AppActionProposal.CreateNote)

        val rem = IntentClassifier.extractAction("Remind me to call mom in 2 hours")
        assertTrue(rem is AppActionProposal.CreateReminder)
        assertEquals(120L, (rem as AppActionProposal.CreateReminder).minutesFromNow)
    }
}
