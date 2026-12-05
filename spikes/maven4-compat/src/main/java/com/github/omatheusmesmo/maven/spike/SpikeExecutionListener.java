package com.github.omatheusmesmo.maven.spike;

import javax.inject.Named;
import javax.inject.Singleton;

import org.apache.maven.execution.AbstractExecutionListener;
import org.apache.maven.execution.ExecutionEvent;

@Named
@Singleton
public class SpikeExecutionListener extends AbstractExecutionListener {

    private final String label;

    public SpikeExecutionListener() {
        this("auto");
    }

    public SpikeExecutionListener(String label) {
        this.label = label;
    }

    @Override
    public void projectDiscoveryStarted(ExecutionEvent event) {
        record("projectDiscoveryStarted");
    }

    @Override
    public void sessionStarted(ExecutionEvent event) {
        record("sessionStarted");
    }

    @Override
    public void sessionEnded(ExecutionEvent event) {
        record("sessionEnded");
    }

    @Override
    public void projectSkipped(ExecutionEvent event) {
        record("projectSkipped");
    }

    @Override
    public void projectStarted(ExecutionEvent event) {
        record("projectStarted");
    }

    @Override
    public void projectSucceeded(ExecutionEvent event) {
        record("projectSucceeded");
    }

    @Override
    public void projectFailed(ExecutionEvent event) {
        record("projectFailed");
    }

    @Override
    public void forkStarted(ExecutionEvent event) {
        record("forkStarted");
    }

    @Override
    public void forkSucceeded(ExecutionEvent event) {
        record("forkSucceeded");
    }

    @Override
    public void forkFailed(ExecutionEvent event) {
        record("forkFailed");
    }

    @Override
    public void mojoSkipped(ExecutionEvent event) {
        record("mojoSkipped");
    }

    @Override
    public void mojoStarted(ExecutionEvent event) {
        record("mojoStarted");
    }

    @Override
    public void mojoSucceeded(ExecutionEvent event) {
        record("mojoSucceeded");
    }

    @Override
    public void mojoFailed(ExecutionEvent event) {
        record("mojoFailed");
    }

    @Override
    public void forkedProjectStarted(ExecutionEvent event) {
        record("forkedProjectStarted");
    }

    @Override
    public void forkedProjectSucceeded(ExecutionEvent event) {
        record("forkedProjectSucceeded");
    }

    @Override
    public void forkedProjectFailed(ExecutionEvent event) {
        record("forkedProjectFailed");
    }

    private void record(String callback) {
        CallbackRecorder.record("listener:" + label + ":" + callback);
    }
}
