package it.unibo.sisco.controller.impl;

import it.unibo.sisco.controller.api.Configuration;
import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.controller.api.SimulationEvents;
import it.unibo.sisco.model.api.simulation.NBodySimulation;
import it.unibo.sisco.model.api.simulation.SimulatorTypes;
import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.impl.entity.BodySets;
import it.unibo.sisco.model.impl.simulation.ExecutorsNBodySimulation;
import it.unibo.sisco.model.impl.simulation.SequentialNBodySimulation;
import it.unibo.sisco.model.impl.simulation.ThreadNBodySimulation;
import it.unibo.sisco.view.api.SimulationView;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import com.google.common.base.Preconditions;

/**
 * Default implementation of {@link Controller}: executes the steps of the
 * simulation one after the other and, if a view is present, displays the state
 * reached after each step and reports simulation lifecycle events.
 *
 * <p>
 * The view is initialised once at the beginning of {@link #run()}. Since the
 * bodies are displayed between two steps, the view always sees a consistent
 * state of the bodies.
 *
 * @author Enrico Bartocetti
 */
public final class SimulationController implements Controller {

    private enum ControllerState {
        TO_INIT,
        CONFIGURED,
        PAUSED,
        RUNNING,
        STEP,
        FINISHED
    }

    // Controller attributes
    private final BlockingQueue<SimulationEvents> eventQueue;
    private final Object stateLock;
    private Set<SimulationEvents> nextReceivableEvents;
    private ControllerState state;
    private Configuration config;

    // Model and View
    private NBodySimulation simulator;
    private SimulationView view;

    /**
     * Creates a controller for an N-body simulation.
     */
    public SimulationController() {
        this.stateLock = new Object();
        this.eventQueue = new LinkedBlockingQueue<>();
        this.nextReceivableEvents = Set.of(SimulationEvents.SET_CONFIGURATION);
        this.state = ControllerState.TO_INIT;
    }

    @Override
    public void run() {
        if (this.view != null) {
            this.view.init();
        }

        while (this.state != ControllerState.FINISHED) {
            if (this.state == ControllerState.RUNNING || this.state == ControllerState.STEP) {
                // If there is an event handle it, otherwise go on
                final SimulationEvents queuedEvent = this.eventQueue.poll();
                if (queuedEvent != null) {
                    this.processEvent(queuedEvent);
                }
            } else {
                // Wait for an event to arrive
                try {
                    this.processEvent(this.eventQueue.take());
                } catch (final InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for a simulation event.", e);
                }
            }

            if (this.state == ControllerState.STEP || this.state == ControllerState.RUNNING) {
                this.executeStep();
            }

            // Go back to pause if there was a single step
            if (this.state == ControllerState.STEP) {
                this.state = ControllerState.PAUSED;
            }
        }
        this.simulator.close();
        if (this.view != null) {
            this.view.simulationOver(this.simulator.getTotalComputeNanos());
        }
    }

    private void processEvent(final SimulationEvents event) {
        switch (event) {
            case SET_CONFIGURATION:
                this.configure();
                if (this.view != null) {
                    this.view.display(
                            this.simulator.getBodies(),
                            this.simulator.getTotalComputeNanos(),
                            this.simulator.getVirtualTime(),
                            this.simulator.getIteration());
                }
                this.state = ControllerState.CONFIGURED;
                break;
            case START:
                if (this.view != null) {
                    this.view.simulationStarted();
                }
                this.state = ControllerState.RUNNING;
                break;
            case PAUSE:
                if (this.view != null) {
                    this.view.simulationPaused();
                }
                this.state = ControllerState.PAUSED;
                break;
            case STEP:
                if (this.view != null) {
                    this.view.simulationSingleStep();
                }
                this.state = ControllerState.STEP;
                break;
            case STOP:
                this.state = ControllerState.FINISHED;
                break;
        }
    }

    private void executeStep() {
        this.simulationStep();
        synchronized (this.stateLock) {
            if (this.simulator.getIteration() >= this.config.iterations()) {
                this.state = ControllerState.FINISHED;
                this.eventQueue.clear();
            }
        }
    }

    private void simulationStep() {
        this.simulator.step();
        if (this.view != null) {
            this.view.display(
                    this.simulator.getBodies(),
                    this.simulator.getTotalComputeNanos(),
                    this.simulator.getVirtualTime(),
                    this.simulator.getIteration());
        }
    }

    @Override
    public void attachView(final SimulationView newView) {
        Preconditions.checkState(this.view == null, "View already attached.");
        this.view = newView;
    }

    @Override
    public void handleEvent(final SimulationEvents event, final Optional<?> data) {
        Preconditions.checkNotNull(event);
        Preconditions.checkNotNull(data);

        synchronized (this.stateLock) {
            Preconditions.checkState(
                    this.state != ControllerState.FINISHED,
                    "The configured number of steps has been reached.");
            // Check if the incoming event is in the allowed ones
            Preconditions.checkState(
                    this.nextReceivableEvents.contains(event),
                    "Invalid event received: " + event);

            // Handle the payload
            if (event == SimulationEvents.SET_CONFIGURATION) {
                Preconditions.checkArgument(
                        data.isPresent() && data.get() instanceof Configuration,
                        "SET_CONFIGURATION requires a Configuration payload.");
                this.config = (Configuration) data.get();
            } else {
                Preconditions.checkArgument(
                        data.isEmpty(),
                        "Event '" + event + "' must have no payload.");
            }
            this.eventQueue.add(event);
            this.nextReceivableEvents = event.getNextPossibleEvents();
        }
    }

    private void configure() {
        final List<Body> bodies = BodySets.random(this.config.bodies());
        final NBodySimulation configuredSimulator = switch (this.config.simulator()) {
            case SimulatorTypes.SEQUENTIAL -> new SequentialNBodySimulation(bodies);
            case SimulatorTypes.SYSTEM_THREAD -> new ThreadNBodySimulation(bodies, this.config.threadsNumber().get());
            case SimulatorTypes.EXECUTORS -> new ExecutorsNBodySimulation(bodies, this.config.threadsNumber().get());
        };
        if (this.view != null) {
            this.view.selectedConfiguration(this.config);
        }
        this.simulator = configuredSimulator;
    }
}
