package co.yamobil.tattoofonts

import kotlin.test.Test
import kotlin.test.assertEquals

class StoreListingTest {
    @Test
    fun appleListingOpensTheLiveApp() {
        assertEquals(
            "https://itunes.apple.com/us/app/tattoo-fonts/id802273000",
            appleStoreListing(),
        )
    }
}
