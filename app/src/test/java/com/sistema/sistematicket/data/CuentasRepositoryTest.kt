package com.sistema.sistematicket.data

import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.utils.Claves
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class CuentasRepositoryTest {
    private val dao = mockk<UsuarioDAO>(relaxed = true)
    private val db = mockk<AppDatabase>().apply { every { usuarioDao() } returns dao }
    private val repo = CuentasRepository(db)
    private val usuario = Usuario(1, "Ana", "ana@example.test", "ClaveAnterior123")

    @Test
    fun iniciaSesionConCorreoNormalizadoYMigraLaClaveAnterior() = runTest {
        coEvery { dao.buscarPorCorreo(usuario.correo) } returns usuario
        assertNull(repo.iniciarSesion("OTRA@example.test", "ClaveAnterior123"))
        assertNull(repo.iniciarSesion(usuario.correo, "ClaveEquivocada1"))
        assertEquals(usuario.id, repo.iniciarSesion(" ANA@EXAMPLE.TEST ", usuario.clave)?.id)
        coVerify { dao.actualizarClave(usuario.id, match { Claves.verificar(usuario.clave, it) }) }
    }

    @Test
    fun actualizaNombreYGeneraRecuperacionConLaClaveActual() = runTest {
        val secreto = slot<String>()
        coEvery { dao.buscarPorId(1) } returns usuario
        coEvery { dao.actualizarRecuperacion(1, capture(secreto)) } just Runs
        repo.cambiarNombre(1, " Ana María ")
        assertNull(repo.generarCodigo(99, "cualquiera"))
        assertNull(repo.generarCodigo(1, "equivocada"))
        val codigo = requireNotNull(repo.generarCodigo(1, usuario.clave))
        assertEquals(22, codigo.length)
        assertNotEquals(codigo, secreto.captured)
        assertTrue(Claves.verificar(codigo, secreto.captured))
        coVerify { dao.actualizarNombre(1, "Ana María") }
    }

    @Test
    fun consumeElCodigoSoloUnaVezAlCambiarLaClave() = runTest {
        val codigo = "Abcdefghijklmnopqrstuv"
        val hash = Claves.hashear(codigo)
        coEvery { dao.buscarPorCorreo(usuario.correo) } returns usuario.copy(recuperacionHash = hash)
        coEvery { dao.usarRecuperacion(1, hash, any()) } returnsMany listOf(1, 0)
        assertFalse(repo.recuperar(usuario.correo, "muy-corto", "Nueva123"))
        assertFalse(repo.recuperar(usuario.correo, "Xbcdefghijklmnopqrstuv", "Nueva123"))
        assertTrue(repo.recuperar(usuario.correo, codigo, "Nueva123"))
        assertFalse(repo.recuperar(usuario.correo, codigo, "Nueva123"))
        coVerify(exactly = 2) { dao.usarRecuperacion(1, hash, match { Claves.verificar("Nueva123", it) }) }
    }
}
