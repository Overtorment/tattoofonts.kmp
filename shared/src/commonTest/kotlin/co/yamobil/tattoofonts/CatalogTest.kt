package co.yamobil.tattoofonts

import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogTest {
    @Test
    fun parsesNameAndFile() {
        val fonts = parseCatalog("alba|alba.ttf\nbleeding cowboys|bleedingcowboys.ttf\n")
        assertEquals("alba", fonts[0].name)
        assertEquals("fonts/alba.ttf", fonts[0].file)
        assertEquals("bleeding cowboys", fonts[1].name)
    }

    @Test
    fun skipsLinesThatAreNotAPair() {
        assertEquals(0, parseCatalog("\nno-pipe\n|onlyfile\nname|\n").size)
    }
}
