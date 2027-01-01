package com.reau.app.service

import com.reau.app.aa.AaCommand
import com.reau.app.aa.ServiceDiscoveryResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The dash control on the phone ([PhoneRemote]) and the destination handed to a navigation app ([NavigationApp]). */
class PhoneRemoteTest {
    private val heard = mutableListOf<PhoneRemote.Ask>()
    private val target: (PhoneRemote.Ask) -> Unit = { heard += it }

    @After
    fun tearDown() = PhoneRemote.detach(target)

    @Test
    fun `an ask reaches the projection that listens, and is dropped with none`() {
        PhoneRemote.press(PhoneRemote.Key.MAP)
        assertFalse(PhoneRemote.listening.value)
        PhoneRemote.attach(target)
        assertTrue(PhoneRemote.listening.value)
        PhoneRemote.press(PhoneRemote.Key.MUSIC)
        PhoneRemote.press(PhoneRemote.Key.MAP, 4_000)
        assertEquals(listOf(PhoneRemote.Ask(PhoneRemote.Key.MUSIC, 0), PhoneRemote.Ask(PhoneRemote.Key.MAP, 4_000)), heard)
    }

    @Test
    fun `a projection that ends late does not silence the next`() {
        val old: (PhoneRemote.Ask) -> Unit = {}
        PhoneRemote.attach(old)
        PhoneRemote.attach(target)
        PhoneRemote.detach(old)
        assertTrue(PhoneRemote.listening.value)
        PhoneRemote.detach(target)
        assertFalse(PhoneRemote.listening.value)
    }

    @Test
    fun `every key it sends is one Android Auto was told of`() {
        for (key in PhoneRemote.Key.entries) {
            val command = key.command as? AaCommand.Key ?: continue
            assertTrue(key.name, command.keycode in ServiceDiscoveryResponse.SUPPORTED_KEYCODES)
        }
    }

    @Test
    fun `a destination is written so that nothing in it changes the address`() {
        assertEquals("google.navigation:q=Calle%2085%20%23%2012-10", NavigationApp.GOOGLE_MAPS.address(" Calle 85 # 12-10 "))
        assertEquals("with nothing typed the app opens to search there", "waze://", NavigationApp.WAZE.address("  "))
        assertEquals("waze://?q=A%26navigate%3Dno&navigate=yes", NavigationApp.WAZE.address("A&navigate=no"))
    }

    @Test
    fun `the projection with Android Auto listens, the wallpaper does not, and the end lets go`() {
        val sides = File("src/main/java/com/reau/app/service/LiveSides.kt").readText()
        assertTrue(sides.contains("if (setup.card == null) {\n            hearRemote(send)\n            homeFirst(joystick, send, session.onButton)"))
        assertTrue(sides.contains("\"remote\" to { PhoneRemote.detach(remoteTarget) },"))
    }
}
