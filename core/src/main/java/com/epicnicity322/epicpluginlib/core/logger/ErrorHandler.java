/*
 * EpicPluginLib - Library with basic utilities for Minecraft plugins.
 * Copyright (C) 2021-2026 Christiano Rangel
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.epicnicity322.epicpluginlib.core.logger;

import com.epicnicity322.epicpluginlib.core.util.PathUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;

/**
 * A class that allows you to print stack traces on files.
 * <p>
 * The report file created by {@link #handle(Throwable, String)} will be in the following format:
 * <pre>{@code
 * =====================================================================
 * >> Please report this file to <authors>
 * >> <website>
 * >>
 * >> <pluginName> v<pluginVersion>
 * =====================================================================
 *
 * <time> <title>
 * <stackTrace>
 *
 * }</pre>
 * Subsequent calls to handle will add it to the same file as so:
 * <pre>{@code
 * <time2> <title2>
 * <stackTrace2>
 *
 * <time3> <title3>
 * <stackTrace3>
 *
 * }</pre>
 * You may use this pattern to facilitate logging on the same file:
 * <pre>{@code
 * ErrorReport report = getErrorHandler();
 * for (Object o : objects) {
 *     try {
 *         doSomething(o);
 *     } catch (Exception e) {
 *         report = report.handle(e, "An error occurred doing something to " + o + ":");
 *     }
 * }
 * }</pre>
 */
public class ErrorHandler implements ErrorReport
{
    private final static @NotNull DateTimeFormatter fileNameFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss");
    private final static @NotNull DateTimeFormatter logFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss.SSS");
    private final int authorsSize;
    private final @NotNull Path errorFolder;
    private final @NotNull String authors;
    private final @NotNull String pluginName;
    private final @NotNull String pluginVersion;
    private final @Nullable String website;
    private @Nullable ConsoleLogger<?> logger;

    public ErrorHandler(@NotNull Path errorFolder, @NotNull String pluginName, @NotNull String pluginVersion, @NotNull Collection<String> authors, @Nullable String website, @Nullable ConsoleLogger<?> logger)
    {
        if (authors.isEmpty()) throw new IllegalArgumentException("Empty collection of authors.");

        this.errorFolder = errorFolder;
        this.authorsSize = authors.size();
        this.authors = authors.toString();
        this.pluginName = pluginName;
        this.pluginVersion = pluginVersion;
        this.website = website;
        this.logger = logger;
    }

    public ErrorHandler(@NotNull Path errorFolder, @NotNull String pluginName, @NotNull String pluginVersion, @NotNull Collection<String> authors, @Nullable String website)
    {
        this(errorFolder, pluginName, pluginVersion, authors, website, null);
    }

    public ErrorHandler(@NotNull Path errorFolder, @NotNull String pluginName, @NotNull String pluginVersion, @NotNull Collection<String> authors)
    {
        this(errorFolder, pluginName, pluginVersion, authors, null, null);
    }

    private static @NotNull String stackTraceToString(@NotNull Throwable throwable)
    {
        StringWriter sw = new StringWriter();
        throwable.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    public void setLogger(@Nullable ConsoleLogger<?> logger)
    {
        this.logger = logger;
    }

    /**
     * {@inheritDoc} Alerts the report to console if a logger is available.
     *
     * @see ErrorHandler
     * @since 3.1
     */
    @Override
    public @NotNull ErrorReport handle(@NotNull Throwable throwable, @NotNull String title)
    {
        LocalDateTime now = LocalDateTime.now();
        Path error = PathUtils.getUniquePath(errorFolder.resolve(now.format(fileNameFormatter) + ".log"));

        try {
            PathUtils.write("=====================================================================" +
                    "\n>> Please report this file to " + authors +
                    (website == null ? "" : "\n>> " + website) +
                    "\n>> " +
                    "\n>> " + pluginName + " v" + pluginVersion +
                    "\n=====================================================================" +
                    "\n" +
                    "\n" + now.format(logFormatter) + "  " + title +
                    "\n" + stackTraceToString(throwable) +
                    "\n", error);

            if (logger != null)
                logger.log("Error report saved in '" + errorFolder.getFileName().toString() + "' folder.", ConsoleLogger.Level.WARN);
        } catch (Throwable t) {
            System.err.println("\nSomething went wrong while reporting an error of \"" + pluginName + "\" plugin.");
            System.err.println("Please contact the developer" + (authorsSize > 1 ? "s" : "") + ": " + authors + "\n");
            System.err.println("Error that was being reported:\n");
            throwable.printStackTrace();
            System.err.println("\nError that occurred while reporting:\n");
            t.printStackTrace();
            System.err.println("\nPlease read the messages above these errors and report them.\n");
        }
        return (throwable1, title1) -> handleAnother(error, throwable1, title1);
    }

    private @NotNull ErrorReport handleAnother(@NotNull Path path, @NotNull Throwable throwable, @NotNull String title)
    {
        try {
            PathUtils.write("\n" + LocalDateTime.now().format(logFormatter) + "  " + title + "\n" + stackTraceToString(throwable) + "\n", path);
        } catch (Throwable t) {
            t.printStackTrace();
        }
        return (throwable1, title1) -> handleAnother(path, throwable1, title1);
    }

    /**
     * @deprecated Use {@link #handle(Throwable, String)}
     */
    @Deprecated
    public void report(@NotNull Throwable throwable, @NotNull String title)
    {
        handle(throwable, title);
    }
}
