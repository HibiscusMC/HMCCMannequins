package com.hibiscusmc.hmccmannequins.service;

/**
 * The lifecycle of a part of the plugin.
 */
public interface Service {

    /**
     * Prepares the service, called once when the plugin enables.
     */
    void start();

    /**
     * Applies the reloaded configuration.
     */
    void reload();

    /**
     * Shuts the service down when the plugin disables.
     */
    void stop();
}