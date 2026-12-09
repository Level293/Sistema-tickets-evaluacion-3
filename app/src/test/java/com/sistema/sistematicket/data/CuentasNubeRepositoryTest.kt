package com.sistema.sistematicket.data

import androidx.room.withTransaction
import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.network.AccesoRemoto
import com.sistema.sistematicket.network.ClaveCuenta
import com.sistema.sistematicket.network.CodigoCuenta
import com.sistema.sistematicket.network.CuentasNube
import com.sistema.sistematicket.network.LoginCuenta
import com.sistema.sistematicket.network.NombreCuenta
import com.sistema.sistematicket.network.PerfilRemoto
import com.sistema.sistematicket.network.RecuperacionCuenta
import com.sistema.sistematicket.network.RegistroCuenta
import com.sistema.sistematicket.network.RolCuenta
import com.sistema.sistematicket.network.SpringCuentasApi
import com.sistema.sistematicket.utils.Claves
import io.mockk.*
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class CuentasNubeRepositoryTest {
    private val dao = mockk<UsuarioDAO>(relaxed = true)
    private val db = mockk<AppDatabase>().apply { every { usuarioDao() } returns dao }
    private val api = mockk<SpringCuentasApi>(relaxUnitFun = true)
    private val nube = mockk<CuentasNube>(relaxUnitFun = true).apply {
        every { this@apply.api } returns this@CuentasNubeRepositoryTest.api
        every { requiereInvitacion } returns true
        every { invitacion } returns "InvitacionFicticiaDePrueba"
        every { vinculada(any()) } returns false
        every { autorizacion(any()) } returns null
    }
    private val repo = CuentasRepository(db, nube)
    private val correo = "ana@example.test"
    private val clave = "ClaveDePrueba123"
    private val token = "Bearer token-ficticio"
    private val codigo = "Abcdefghijklmnopqrstuv"
    private val acceso = AccesoRemoto(PerfilRemoto(correo, "Ana en Neon", "SOLICITANTE"), "token-ficticio")
    private val local = Usuario(7, "Ana local", correo, clave, "ADMINISTRADOR")

    @Before
    fun ejecutarElBloqueDeTransaccionConUnDaoDePrueba() {
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers { secondArg<suspend () -> Any?>().invoke() }
    }

    @After
    fun restaurarRoom() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    @Test
    fun registraConCorreoNormalizadoYMarcaLaCuentaVinculada() = runTest {
        val datos = RegistroCuenta(correo, "Ana López", clave, nube.invitacion, true)
        coEvery { api.registrar(datos) } returns acceso.perfil

        assertTrue(repo.requiereInvitacion)
        assertEquals(nube.invitacion, repo.invitacionGuardada)
        assertTrue(repo.registrar(" Ana López ", " ANA@EXAMPLE.TEST ", clave, " ${nube.invitacion} ", true))
        verify { nube.marcarVinculada(correo) }
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun rechazaCamposInvalidosYCorreosDuplicados() = runTest {
        assertFalse(repo.registrar("A", correo, clave))
        assertFalse(repo.registrar("Ana", "sin-arroba", clave))
        assertFalse(repo.registrar("Ana", correo, "corta"))
        coVerify(exactly = 0) { api.registrar(any()) }

        coEvery { api.registrar(any()) } throws errorHttp(409)
        assertFalse(repo.registrar("Ana", correo, clave))
        verify(exactly = 0) { nube.marcarVinculada(any()) }
    }

    @Test
    fun registraUnaCuentaLocalSoloCuandoNoHayServicioConfigurado() = runTest {
        val repoLocal = CuentasRepository(db)
        coEvery { dao.buscarPorCorreo(correo) } returns null
        coEvery { dao.contar() } returnsMany listOf(0, 1)

        assertTrue(repoLocal.registrar("Ana López", correo, clave))
        coVerify { dao.insertar(match { it.rol == "ADMINISTRADOR" && Claves.verificar(clave, it.clave) }) }
        assertTrue(repoLocal.registrar("Ana López", correo, clave))
        coVerify { dao.insertar(match { it.rol == "SOLICITANTE" }) }

        coEvery { dao.buscarPorCorreo(correo) } returns local
        assertFalse(repoLocal.registrar("Ana López", correo, clave))
    }

    @Test
    fun unaInstalacionLimpiaRecuperaElPerfilYGuardaLaSesion() = runTest {
        var perfilLocal: Usuario? = null
        coEvery { dao.buscarPorCorreo(correo) } answers { perfilLocal }
        coEvery { dao.insertar(any()) } coAnswers { perfilLocal = firstArg<Usuario>().copy(id = 42) }
        coEvery { api.entrar(LoginCuenta(correo, clave)) } returns acceso

        val resultado = requireNotNull(repo.iniciarSesion(" ANA@EXAMPLE.TEST ", clave))
        assertEquals(42, resultado.id)
        assertEquals(acceso.perfil.nombre, resultado.nombre)
        assertEquals(acceso.perfil.rol, resultado.rol)
        assertNotEquals(clave, resultado.clave)
        assertTrue(Claves.verificar(clave, resultado.clave))
        verify { nube.guardarAcceso(acceso) }
    }

    @Test
    fun iniciarSesionActualizaElPerfilCacheadoSinCambiarSuId() = runTest {
        coEvery { dao.buscarPorCorreo(correo) } returns local.copy(recuperacionHash = "codigo-antiguo")
        coEvery { api.entrar(LoginCuenta(correo, clave)) } returns acceso

        val actualizado = requireNotNull(repo.iniciarSesion(correo, clave))

        assertEquals(local.id, actualizado.id)
        assertEquals("SOLICITANTE", actualizado.rol)
        assertNull(actualizado.recuperacionHash)
        coVerify { dao.actualizarDesdeNube(local.id, "Ana en Neon", "SOLICITANTE", match { Claves.verificar(clave, it) }) }
    }

    @Test
    fun unaCuentaVinculadaNoPuedeEntrarConUnaClaveQueNeonRechaza() = runTest {
        every { nube.vinculada(correo) } returns true
        coEvery { api.entrar(any()) } throws errorHttp(401)
        coEvery { dao.buscarPorCorreo(correo) } returns local

        assertNull(repo.iniciarSesion(correo, clave))
        verify(exactly = 0) { nube.guardarAcceso(any()) }
    }

    @Test
    fun unUsuarioAntiguoPuedeEntrarLocalmenteAntesDeVincular() = runTest {
        coEvery { api.entrar(any()) } throws errorHttp(401)
        coEvery { dao.buscarPorCorreo(correo) } returns local

        assertEquals(local.id, repo.iniciarSesion(correo, clave)?.id)
    }

    @Test
    fun sinInternetElPerfilLocalPermiteEntrarSiLaClaveCoincide() = runTest {
        val sinRed = IOException("Sin conexión de prueba")
        coEvery { api.entrar(any()) } throws sinRed
        coEvery { dao.buscarPorCorreo(correo) } returns local

        assertEquals(local.id, repo.iniciarSesion(correo, clave)?.id)
        val error = runCatching { repo.iniciarSesion(correo, "ClaveDistinta123") }.exceptionOrNull()
        assertSame(sinRed, error)
    }

    @Test
    fun vinculaUnaCuentaLocalYRecuperaSuSesionAlReintentar() = runTest {
        coEvery { dao.buscarPorCorreo(correo) } returns local
        assertFalse(repo.vincular(local, "Equivocada123", nube.invitacion))
        coVerify(exactly = 0) { api.registrar(any()) }

        val datos = RegistroCuenta(correo, local.nombre, clave, nube.invitacion, true)
        coEvery { api.registrar(datos) } returns acceso.perfil
        coEvery { api.entrar(LoginCuenta(correo, clave)) } returns acceso
        assertTrue(repo.vincular(local, clave, nube.invitacion))

        coEvery { api.registrar(datos) } throws errorHttp(409)
        assertTrue(repo.vincular(local, clave, nube.invitacion))
        verify(exactly = 2) { nube.guardarAcceso(acceso) }
    }

    @Test
    fun cambiarNombreGuardaPrimeroEnNeonYDespuesEnRoom() = runTest {
        autorizar(local)
        coEvery { api.cambiarNombre(token, NombreCuenta("Ana María")) } returns acceso.perfil

        repo.cambiarNombre(local.id, " Ana María ")

        coVerifyOrder {
            api.cambiarNombre(token, NombreCuenta("Ana María"))
            dao.actualizarNombre(local.id, "Ana María")
        }
    }

    @Test
    fun editarUnaCuentaVinculadaSinSesionPideEntrarDeNuevo() = runTest {
        coEvery { dao.buscarPorId(local.id) } returns local
        every { nube.vinculada(correo) } returns true

        val error = runCatching { repo.cambiarNombre(local.id, "Ana María") }.exceptionOrNull()

        assertTrue(error is IOException)
        coVerify(exactly = 0) { dao.actualizarNombre(any(), any()) }
    }

    @Test
    fun generaUnCodigoRemotoSoloConLaContrasenaCorrecta() = runTest {
        autorizar(local)
        coEvery { api.generarCodigo(token, ClaveCuenta(clave)) } returns CodigoCuenta(codigo)
        coEvery { api.generarCodigo(token, ClaveCuenta("Errada123")) } throws errorHttp(401)

        assertEquals(codigo, repo.generarCodigo(local.id, clave))
        assertNull(repo.generarCodigo(local.id, "Errada123"))
        coVerify(exactly = 0) { dao.actualizarRecuperacion(any(), any()) }
    }

    @Test
    fun puedeRestablecerLaClaveEnOtraInstalacionYRechazaUnCodigoUsado() = runTest {
        val datos = RecuperacionCuenta(correo, codigo, "NuevaClave456")
        coEvery { dao.buscarPorCorreo(correo) } returns null
        coEvery { api.recuperar(datos) } just Runs

        assertTrue(repo.recuperar(correo, codigo, "NuevaClave456"))
        coVerify(exactly = 0) { dao.actualizarClave(any(), any()) }

        coEvery { api.recuperar(datos) } throws errorHttp(401)
        assertFalse(repo.recuperar(correo, codigo, "NuevaClave456"))
    }

    @Test
    fun recuperacionRemotaActualizaLaClaveDelPerfilLocal() = runTest {
        every { nube.vinculada(correo) } returns true
        coEvery { dao.buscarPorCorreo(correo) } returns local

        assertTrue(repo.recuperar(correo, codigo, "NuevaClave456"))

        coVerify { dao.actualizarClave(local.id, match { Claves.verificar("NuevaClave456", it) }) }
        coVerify(exactly = 0) { dao.usarRecuperacion(any(), any(), any()) }
    }

    @Test
    fun soloElAdministradorActualizaRolesYReflejaLaRespuestaEnRoom() = runTest {
        val destino = "auxiliar@example.test"
        val datos = RolCuenta(destino, "RESPONSABLE")
        coEvery { dao.buscarPorId(local.id) } returns local.copy(rol = "SOLICITANTE")
        assertFalse(repo.cambiarRol(local.id, destino, RolUsuario.RESPONSABLE))

        autorizar(local)
        assertFalse(repo.cambiarRol(local.id, correo, RolUsuario.RESPONSABLE))
        coEvery { api.cambiarRol(token, datos) } throws errorHttp(404)
        assertFalse(repo.cambiarRol(local.id, destino, RolUsuario.RESPONSABLE))
        coEvery { api.cambiarRol(token, datos) } just Runs
        assertTrue(repo.cambiarRol(local.id, " AUXILIAR@EXAMPLE.TEST ", RolUsuario.RESPONSABLE))
        coVerify(exactly = 1) { dao.cambiarRol(destino, "RESPONSABLE") }
    }

    @Test
    fun cerrarSesionQuitaLaSesionLocalInclusoSiNoHayInternet() = runTest {
        repo.cerrarSesionRemota(local)
        coVerify(exactly = 0) { api.cerrar(any()) }

        autorizar(local)
        val sinRed = IOException("Sin conexión de prueba")
        coEvery { api.cerrar(token) } throws sinRed

        assertSame(sinRed, runCatching { repo.cerrarSesionRemota(local) }.exceptionOrNull())
        verify { nube.quitarAcceso() }
    }

    private fun autorizar(usuario: Usuario) {
        coEvery { dao.buscarPorId(usuario.id) } returns usuario
        every { nube.vinculada(usuario.correo) } returns true
        every { nube.autorizacion(usuario.correo) } returns token
    }

    private fun errorHttp(codigo: Int) = HttpException(Response.error<Unit>(codigo, "Respuesta de prueba".toResponseBody()))
}
