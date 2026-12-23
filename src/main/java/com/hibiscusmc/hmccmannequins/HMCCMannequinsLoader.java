package com.hibiscusmc.hmccmannequins;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

@SuppressWarnings("UnstableApiUsage")
public final class HMCCMannequinsLoader implements PluginLoader {

    @Override
    public void classloader(@NotNull PluginClasspathBuilder builder) {
        Properties versions = readLibraryVersions();
        MavenLibraryResolver resolver = new MavenLibraryResolver();

        resolver.addRepository(new RemoteRepository.Builder("central", "default", MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR).build());
        resolver.addDependency(new Dependency(new DefaultArtifact("com.zaxxer:HikariCP:" + versions.getProperty("hikaricp")), null));
        resolver.addDependency(new Dependency(new DefaultArtifact("com.h2database:h2:" + versions.getProperty("h2")), null));
        resolver.addDependency(new Dependency(new DefaultArtifact("org.mariadb.jdbc:mariadb-java-client:" + versions.getProperty("mariadb")), null));

        builder.addLibrary(resolver);
    }

    private static Properties readLibraryVersions() {
        Properties properties = new Properties();

        try (InputStream stream = HMCCMannequinsLoader.class.getResourceAsStream("/libraries.properties")) {
            properties.load(stream);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        return properties;
    }
}