package org.springframework.core.io;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

/**
 * 资源抽象接口
 */
public interface Resource {

    /**
     * 资源是否存在
     */
    boolean exists();

    /**
     * 获取资源输入流
     */
    InputStream getInputStream() throws IOException;

    /**
     * 获取资源 URL
     */
    URL getURL() throws IOException;

    /**
     * 获取文件名
     */
    String getFilename();

    /**
     * 获取资源描述
     */
    String getDescription();
}
