package com.madixnexus.desktop.core

import com.sun.jna.Structure
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** بنى webauthn.h في الذاكرة: أي حقل في غير مكانه يعني جواباً خاطئاً من ويندوز أو توقف التطبيق */
class PasskeysTest {
    private fun offsets(s: Structure): List<Int> {
        val get = Structure::class.java.getDeclaredMethod("fieldOffset", String::class.java).apply { isAccessible = true }
        return s.javaClass.let { c -> generateSequence(c as Class<*>) { it.superclass }.firstNotNullOf { it.getAnnotation(Structure.FieldOrder::class.java) } }.value.map { get.invoke(s, it) as Int }
    }

    private fun same(name: String, s: Structure, size: Int, vararg at: Int) {
        assertEquals("$name: مواضع الحقول", at.toList(), offsets(s))
        assertEquals("$name: المقاس", size, s.size())
    }

    @Test
    fun structuresMatchTheWindowsHeader() {
        same("RP_ENTITY", WebAuthn.Rp("madix.org", "Madix"), 32, 0, 8, 16, 24)
        same("USER_ENTITY", WebAuthn.User(byteArrayOf(1), "a", "b"), 40, 0, 4, 8, 16, 24, 32)
        same("COSE_PARAMETER", WebAuthn.Param(), 24, 0, 8, 16)
        same("COSE_PARAMETERS", WebAuthn.Params(), 16, 0, 8)
        same("CLIENT_DATA", WebAuthn.ClientData(byteArrayOf(1)), 24, 0, 4, 8, 16)
        same("CREDENTIAL", WebAuthn.Credential(), 24, 0, 4, 8, 16)
        same("MAKE_OPTIONS", WebAuthn.MakeOptions(), 64, 0, 4, 8, 16, 24, 32, 40, 44, 48, 52, 56)
        same("GET_OPTIONS", WebAuthn.GetOptions(), 56, 0, 4, 8, 16, 24, 32, 40, 44, 48)
        same("ATTESTATION", WebAuthn.Attestation(null), 96, 0, 8, 16, 24, 32, 40, 48, 56, 64, 72, 80, 88)
        same("ASSERTION", WebAuthn.Assertion(null), 72, 0, 4, 8, 16, 24, 32, 36, 40, 48, 56, 64)
        same("LIST_OPTIONS", WebAuthn.ListOptions("madix.org"), 24, 0, 8, 16)
        same("DETAILS", WebAuthn.Details(null), 40, 0, 4, 8, 16, 24, 32)
    }

    @Test
    fun listsAreContiguousInMemory() {
        val p = WebAuthn.params(listOf(-7, -257))
        assertEquals(2, p.cCredentialParameters)
        assertEquals(listOf(-7, -257), listOf(16L, 40L).map { p.pCredentialParameters!!.getInt(it) })
        val c = WebAuthn.credentials(listOf(byteArrayOf(1, 2, 3), byteArrayOf(9)))!!
        val at = c[0].pointer
        assertEquals(listOf(3, 1), listOf(4L, 28L).map { at.getInt(it) })
        assertArrayEquals(byteArrayOf(9), at.getPointer(32).getByteArray(0, 1))
        assertEquals(null, WebAuthn.credentials(emptyList()))
    }

    @Test
    fun signsForTheServersOwnAddress() =
        assertEquals("""{"type":"webauthn.get","challenge":"abc","origin":"https://madix.org","crossOrigin":false}""", String(clientData("webauthn.get", "abc", "madix.org")))
}
