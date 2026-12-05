package dev.omatheusmesmo.maven.notifications;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.maven.execution.DefaultMavenExecutionRequest;
import org.apache.maven.execution.DefaultMavenExecutionResult;
import org.apache.maven.execution.ExecutionEvent;
import org.apache.maven.execution.ExecutionListener;
import org.apache.maven.execution.MavenExecutionResult;
import org.apache.maven.execution.MavenSession;
import org.apache.maven.model.Plugin;
import org.apache.maven.plugin.MojoExecution;
import org.apache.maven.project.MavenProject;
import org.junit.jupiter.api.Test;

class BuildEventListenerTest {

    private final List<BuildSummary> published = new ArrayList<>();

    @Test
    void forwardsEveryCallbackToTheExistingListener() throws IllegalAccessException, InvocationTargetException {
        List<String> forwarded = new ArrayList<>();
        ExecutionListener existing = (ExecutionListener) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {ExecutionListener.class},
                (proxy, method, arguments) -> {
                    forwarded.add(method.getName());
                    return null;
                });
        BuildEventListener listener = listener(existing);
        ExecutionEvent event = event(new DefaultMavenExecutionResult());
        List<String> invoked = new ArrayList<>();

        for (Method method : ExecutionListener.class.getMethods()) {
            method.invoke(listener, event);
            invoked.add(method.getName());
        }

        assertEquals(invoked, forwarded);
    }

    @Test
    void publishesOneSummaryFromTheEventStream() {
        BuildEventListener listener = listener(null);
        MavenExecutionResult result = new DefaultMavenExecutionResult();
        result.addException(new IllegalStateException("tests failed"));
        ExecutionEvent event = event(result);

        listener.sessionStarted(event);
        listener.projectStarted(event);
        listener.mojoFailed(event);
        listener.projectFailed(event);
        listener.sessionEnded(event);
        listener.complete(true);

        assertEquals(1, published.size());
        assertEquals(Outcome.FAILURE, published.get(0).outcome());
        assertEquals(
                List.of(new ModuleFailure("core", Optional.of("surefire:test"), true)),
                published.get(0).failures());
    }

    @Test
    void summaryIsNamedAfterTheTopLevelProject() {
        BuildEventListener listener = listener(null);

        listener.sessionStarted(event(new DefaultMavenExecutionResult()));
        listener.complete(false);

        assertEquals("core", published.get(0).project());
    }

    @Test
    void summaryKeepsTheDirectoryNameWhenNoProjectWasRead() {
        listener(null).complete(true);

        assertEquals("directory", published.get(0).project());
    }

    @Test
    void recordingProblemsNeverReachTheBuild() {
        BuildEventListener listener = listener(null);
        ExecutionEvent empty = (ExecutionEvent) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {ExecutionEvent.class},
                (proxy, method, arguments) -> null);

        assertDoesNotThrow(() -> {
            listener.projectStarted(empty);
            listener.mojoSucceeded(empty);
            listener.sessionEnded(empty);
        });
    }

    private BuildEventListener listener(ExecutionListener existing) {
        return new BuildEventListener(existing, new EventAggregator(System::nanoTime, Optional.empty(), "directory"), published::add);
    }

    @SuppressWarnings("deprecation")
    private ExecutionEvent event(MavenExecutionResult result) {
        MavenSession session = new MavenSession(null, null, new DefaultMavenExecutionRequest(), result);
        MavenProject project = new MavenProject();
        project.setGroupId("g");
        project.setArtifactId("core");
        session.setProjects(List.of(project));
        session.setCurrentProject(project);
        Plugin plugin = new Plugin();
        plugin.setArtifactId("maven-surefire-plugin");
        MojoExecution mojo = new MojoExecution(plugin, "test", "default-test");
        return (ExecutionEvent) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {ExecutionEvent.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "getSession" -> session;
                    case "getProject" -> project;
                    case "getMojoExecution" -> mojo;
                    default -> null;
                });
    }
}
