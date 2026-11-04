import androidx.compose.ui.window.*
import data.db.PostgresService
import data.repository.*
import domain.*
import kotlinx.coroutines.runBlocking
import methodeast.composeapp.generated.resources.Res
import methodeast.composeapp.generated.resources.avatar
import org.jetbrains.compose.resources.painterResource
import service.ServiceLocator
import ui.app.App
import java.awt.Dimension

fun main() {
    registerServices()

    application {
        val icon = painterResource(Res.drawable.avatar)
        val trayState = rememberTrayState()
        if (isTraySupported) {
            Tray(
                state = trayState,
                icon = icon,
                menu = {
                    Item(text = "Send Notification", onClick = {
                        trayState.sendNotification(
                            Notification(
                                title = "Notification",
                                message = "This is KMP desktop app notification"
                            )
                        )
                    })
                }
            )
        }
        Window(
            onCloseRequest = { runBlocking { ServiceLocator.get<PostgresService>().disconnect() }; exitApplication() },
            title = "MethodEast",
        ) {
            window.minimumSize = Dimension(640, 480)
            App()
        }
    }
}

private fun registerServices() {
    ServiceLocator.singleton { PostgresService() }
    ServiceLocator.singleton<UsersRepository> { UsersDataRepository() }
    ServiceLocator.singleton<RolesRepository> { RolesDataRepository() }
    ServiceLocator.singleton<ProjectsRepository> { ProjectsDataRepository() }
    ServiceLocator.singleton<ProjectStagesRepository> { ProjectStagesDataRepository() }
    ServiceLocator.singleton<AttachmentsRepository> { AttachmentsDataRepository() }
    ServiceLocator.singleton<ProjectStageMembersRepository> { ProjectStageMembersDataRepository() }
}