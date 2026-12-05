package dev.omatheusmesmo.maven.notifications;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Launches the toast without waiting, because a cold PowerShell start often exceeds the notifier timeout. */
public final class WindowsNotifier implements Notifier {

    static final String TITLE_VARIABLE = "MVN_NOTIFICATION_TITLE";
    static final String BODY_VARIABLE = "MVN_NOTIFICATION_BODY";

    private static final Logger LOGGER = LoggerFactory.getLogger(WindowsNotifier.class);
    private static final String SCRIPT =
            """
            [Windows.UI.Notifications.ToastNotificationManager, Windows.UI.Notifications, ContentType = WindowsRuntime] | Out-Null;
            [Windows.Data.Xml.Dom.XmlDocument, Windows.Data.Xml.Dom.XmlDocument, ContentType = WindowsRuntime] | Out-Null;
            $title = [System.Security.SecurityElement]::Escape($env:MVN_NOTIFICATION_TITLE);
            $body = [System.Security.SecurityElement]::Escape($env:MVN_NOTIFICATION_BODY);
            $xml = New-Object Windows.Data.Xml.Dom.XmlDocument;
            $xml.LoadXml('<toast><visual><binding template=''ToastGeneric''><text>' + $title + '</text><text>' + $body + '</text></binding></visual>%s</toast>');
            $app = '{1AC14E77-02E7-4E5D-B744-2EB1AE5198B7}\\WindowsPowerShell\\v1.0\\powershell.exe';
            [Windows.UI.Notifications.ToastNotificationManager]::CreateToastNotifier($app).Show([Windows.UI.Notifications.ToastNotification]::new($xml));
            """;

    private final CommandRunner runner;
    private final boolean sound;

    public WindowsNotifier(CommandRunner runner, boolean sound) {
        this.runner = runner;
        this.sound = sound;
    }

    @Override
    public void send(Notification notification) {
        List<String> command = List.of(
                "powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
                SCRIPT.formatted(audio(notification.outcome())));
        Map<String, String> text = Map.of(TITLE_VARIABLE, notification.title(), BODY_VARIABLE, notification.body());
        if (!runner.launch(command, text)) {
            LOGGER.debug("PowerShell is not available");
        }
    }

    private String audio(Outcome outcome) {
        if (!sound) {
            return "<audio silent=''true''/>";
        }
        String event = outcome == Outcome.SUCCESS ? "Default" : "Reminder";
        return "<audio src=''ms-winsoundevent:Notification." + event + "''/>";
    }
}
