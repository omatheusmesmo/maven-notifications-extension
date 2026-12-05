package com.github.omatheusmesmo.maven.spike;

import javax.inject.Named;
import javax.inject.Singleton;

import org.apache.maven.AbstractMavenLifecycleParticipant;
import org.apache.maven.execution.ExecutionListener;
import org.apache.maven.execution.MavenSession;

@Named
@Singleton
public class SpikeLifecycleParticipant extends AbstractMavenLifecycleParticipant {

    @Override
    public void afterSessionStart(MavenSession session) {
        CallbackRecorder.record("participant:afterSessionStart");
        ExecutionListener previous = session.getRequest().getExecutionListener();
        session.getRequest().setExecutionListener(new ChainingExecutionListener(previous));
    }

    @Override
    public void afterProjectsRead(MavenSession session) {
        CallbackRecorder.record("participant:afterProjectsRead:" + session.getProjects().size());
    }

    @Override
    public void afterSessionEnd(MavenSession session) {
        CallbackRecorder.record("participant:afterSessionEnd");
    }
}
