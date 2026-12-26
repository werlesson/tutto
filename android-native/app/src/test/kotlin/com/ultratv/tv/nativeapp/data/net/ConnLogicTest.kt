package com.ultratv.tv.nativeapp.data.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** De quem é a culpa quando trava. */
class ConnLogicTest {
    private val ok = ConnSample(internetMbps = 80f, server = ListServer.OK, serverMs = 300, listMbps = 30f)

    @Test fun conclusoes() {
        assertEquals(ConnVerdict.GOOD, ConnLogic.verdict(ok))
        assertEquals(ConnVerdict.SLOW_INTERNET, ConnLogic.verdict(ok.copy(internetMbps = 4f, listMbps = 3f)))
        assertEquals(ConnVerdict.LIST_SLOW, ConnLogic.verdict(ok.copy(listMbps = 2f)))
        assertEquals(ConnVerdict.LIST_SLOW, ConnLogic.verdict(ok.copy(serverMs = 6_000)))
        assertEquals(ConnVerdict.LIST_DOWN, ConnLogic.verdict(ok.copy(server = ListServer.DOWN, listMbps = null)))
        assertEquals(ConnVerdict.LIST_REFUSED, ConnLogic.verdict(ok.copy(server = ListServer.REFUSED, listMbps = null)))
        assertEquals(ConnVerdict.NO_INTERNET, ConnLogic.verdict(ConnSample(server = ListServer.DOWN)))
        assertEquals(ConnVerdict.GOOD_PARTIAL, ConnLogic.verdict(ok.copy(listMbps = null, busy = true)))
        assertEquals("servidor de medida bloqueado, mas a lista responde", ConnVerdict.GOOD_PARTIAL, ConnLogic.verdict(ok.copy(internetMbps = null)))
    }

    @Test fun velocidade() {
        assertEquals(8f, ConnLogic.mbps(5_000_000, 5_000)!!, 0.01f)
        assertNull(ConnLogic.mbps(2_000, 5_000))
    }
}
