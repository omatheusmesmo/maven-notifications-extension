package dev.omatheusmesmo.maven.notifications;

import javax.inject.Named;
import javax.inject.Singleton;

import org.apache.maven.AbstractMavenLifecycleParticipant;
import org.apache.maven.MavenExecutionException;
import org.apache.maven.execution.MavenSession;

@Named
@Singleton
public class NotificationsLifecycleParticipant extends AbstractMavenLifecycleParticipant {

    @Override
    public void afterSessionStart(MavenSession session) throws MavenExecutionException {
    }

    @Override
    public void afterSessionEnd(MavenSession session) throws MavenExecutionException {
    }
}
