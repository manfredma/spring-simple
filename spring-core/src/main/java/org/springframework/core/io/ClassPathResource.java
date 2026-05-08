package org.springframework.core.io;

import org.springframework.util.Assert;
import org.springframework.util.ClassUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

/**
 * Classpath 资源实现
 */
public class ClassPathResource implements Resource {

    private final String path;
    private final ClassLoader classLoader;

    public ClassPathResource(String path) {
        this(path, (ClassLoader) null);
    }

    public ClassPathResource(String path, ClassLoader classLoader) {
        Assert.notNull(path, "Path must not be null");
        String pathToUse = path;
        if (pathToUse.startsWith("/")) {
            pathToUse = pathToUse.substring(1);
        }
        this.path = pathToUse;
        this.classLoader = classLoader != null ? classLoader : ClassUtils.getDefaultClassLoader();
    }

    @Override
    public boolean exists() {
        return classLoader.getResource(path) != null;
    }

    @Override
    public InputStream getInputStream() throws IOException {
        InputStream is = classLoader.getResourceAsStream(path);
        if (is == null) {
            throw new IOException("Cannot open resource [" + path + "] because it does not exist");
        }
        return is;
    }

    @Override
    public URL getURL() throws IOException {
        URL url = classLoader.getResource(path);
        if (url == null) {
            throw new IOException("Cannot locate resource [" + path + "]");
        }
        return url;
    }

    @Override
    public String getFilename() {
        int index = path.lastIndexOf('/');
        return index >= 0 ? path.substring(index + 1) : path;
    }

    @Override
    public String getDescription() {
        return "class path resource [" + path + "]";
    }

    public String getPath() {
        return path;
    }

    @Override
    public String toString() {
        return getDescription();
    }
}
