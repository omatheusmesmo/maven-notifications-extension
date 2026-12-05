package com.github.omatheusmesmo.maven.spike;

import org.apache.maven.execution.AbstractExecutionListener;
import org.apache.maven.execution.ExecutionEvent;
import org.apache.maven.execution.ExecutionListener;

public class ChainingExecutionListener extends AbstractExecutionListener {

    private final SpikeExecutionListener recorder;
    private final ExecutionListener delegate;

    public ChainingExecutionListener(ExecutionListener delegate) {
        this.recorder = new SpikeExecutionListener("chained");
        this.delegate = delegate;
    }

    @Override
    public void projectDiscoveryStarted(ExecutionEvent event) {
        recorder.projectDiscoveryStarted(event);
        if (delegate != null) {
            delegate.projectDiscoveryStarted(event);
        }
    }

    @Override
    public void sessionStarted(ExecutionEvent event) {
        recorder.sessionStarted(event);
        if (delegate != null) {
            delegate.sessionStarted(event);
        }
    }

    @Override
    public void sessionEnded(ExecutionEvent event) {
        recorder.sessionEnded(event);
        if (delegate != null) {
            delegate.sessionEnded(event);
        }
    }

    @Override
    public void projectSkipped(ExecutionEvent event) {
        recorder.projectSkipped(event);
        if (delegate != null) {
            delegate.projectSkipped(event);
        }
    }

    @Override
    public void projectStarted(ExecutionEvent event) {
        recorder.projectStarted(event);
        if (delegate != null) {
            delegate.projectStarted(event);
        }
    }

    @Override
    public void projectSucceeded(ExecutionEvent event) {
        recorder.projectSucceeded(event);
        if (delegate != null) {
            delegate.projectSucceeded(event);
        }
    }

    @Override
    public void projectFailed(ExecutionEvent event) {
        recorder.projectFailed(event);
        if (delegate != null) {
            delegate.projectFailed(event);
        }
    }

    @Override
    public void forkStarted(ExecutionEvent event) {
        recorder.forkStarted(event);
        if (delegate != null) {
            delegate.forkStarted(event);
        }
    }

    @Override
    public void forkSucceeded(ExecutionEvent event) {
        recorder.forkSucceeded(event);
        if (delegate != null) {
            delegate.forkSucceeded(event);
        }
    }

    @Override
    public void forkFailed(ExecutionEvent event) {
        recorder.forkFailed(event);
        if (delegate != null) {
            delegate.forkFailed(event);
        }
    }

    @Override
    public void mojoSkipped(ExecutionEvent event) {
        recorder.mojoSkipped(event);
        if (delegate != null) {
            delegate.mojoSkipped(event);
        }
    }

    @Override
    public void mojoStarted(ExecutionEvent event) {
        recorder.mojoStarted(event);
        if (delegate != null) {
            delegate.mojoStarted(event);
        }
    }

    @Override
    public void mojoSucceeded(ExecutionEvent event) {
        recorder.mojoSucceeded(event);
        if (delegate != null) {
            delegate.mojoSucceeded(event);
        }
    }

    @Override
    public void mojoFailed(ExecutionEvent event) {
        recorder.mojoFailed(event);
        if (delegate != null) {
            delegate.mojoFailed(event);
        }
    }

    @Override
    public void forkedProjectStarted(ExecutionEvent event) {
        recorder.forkedProjectStarted(event);
        if (delegate != null) {
            delegate.forkedProjectStarted(event);
        }
    }

    @Override
    public void forkedProjectSucceeded(ExecutionEvent event) {
        recorder.forkedProjectSucceeded(event);
        if (delegate != null) {
            delegate.forkedProjectSucceeded(event);
        }
    }

    @Override
    public void forkedProjectFailed(ExecutionEvent event) {
        recorder.forkedProjectFailed(event);
        if (delegate != null) {
            delegate.forkedProjectFailed(event);
        }
    }
}
