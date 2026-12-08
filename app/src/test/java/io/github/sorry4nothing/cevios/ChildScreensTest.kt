package io.github.sorry4nothing.cevios

import io.github.sorry4nothing.cevios.child.ChildChat
import io.github.sorry4nothing.cevios.info.InfoPage
import io.github.sorry4nothing.cevios.lager.LiveArea
import io.github.sorry4nothing.cevios.lager.PlanArea
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/** Die Seiten, die ein Kinder-Konto öffnen darf (K0): alles andere führt zurück auf den Reiter. */
class ChildScreensTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val allowedAlways = listOf(Screen.Home, Screen.Program("p"), Screen.Profile, Screen.Appearance, Screen.Info(InfoPage.PRIVACY))

    private val notForChildren = listOf(
        Screen.Phone, Screen.Notifications, Screen.Password, Screen.Registrations("p"), Screen.Event("e"), Screen.Proposal, Screen.Requests,
        Screen.RoomRequest, Screen.RoomDecisions, Screen.ShopCart, Screen.ShopSent, Screen.ShopOrders, Screen.LockCalendar,
        Screen.Queue, Screen.Task("t"), Screen.Ressorts, Screen.Meetings, Screen.Mentions, Screen.Plan(PlanArea.ROOMS), Screen.Live(LiveArea.TODAY),
        Screen.Inbox, Screen.LagerNotifications, Screen.Pinboard, Screen.CampChat, Screen.DirectConflict, Screen.Conflict("c"),
    )

    @Test
    fun aChildOpensTheProgramPagesAndProfileInEverySetting() {
        ChildChat.entries.forEach { chat -> allowedAlways.forEach { assertTrue("$it", it.allowedForChild(chat)) } }
    }

    @Test
    fun aChildNeverOpensRequestsRoomsShopCampPhoneOrNotifications() {
        ChildChat.entries.forEach { chat -> notForChildren.forEach { assertFalse("$it", it.allowedForChild(chat)) } }
    }

    @Test
    fun theChatPageNeedsTheChatToBeOn() {
        assertFalse(Screen.Chat("c").allowedForChild(ChildChat.OFF))
        assertTrue(Screen.Chat("c").allowedForChild(ChildChat.READ))
        assertTrue(Screen.Chat("c").allowedForChild(ChildChat.WRITE))
        assertFalse(Screen.PermissionExplain.allowedForChild(ChildChat.OFF))
        assertTrue(Screen.PermissionExplain.allowedForChild(ChildChat.READ))
    }
}
