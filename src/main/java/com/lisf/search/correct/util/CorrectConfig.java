package com.lisf.search.correct.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStreamReader;
import java.util.Properties;

/**
 * 全局配置
 *
 * @author lisf
 */
public class CorrectConfig {

    /**
     * 全局配置的日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(CorrectConfig.class);

    /**
     * 全局配置的实例
     */
    private static CorrectConfig instance = null;

    /**
     * 全局配置获取实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 配置资源信息
     */
    private Properties config = null;

    private CorrectConfig() throws Exception {
        ClassLoader classLoader = CorrectConfig.class.getClassLoader();
        this.config = new Properties();
        this.config.load(new InputStreamReader(classLoader.getResourceAsStream(CorrectConstants.CONFIG_PATH), CorrectConstants.DEFAULT_DATA_CHARSET));
        classLoader = null;
    }

    /**
     * 获取全局配置实例
     *
     * @return 全局配置实例
     */
    public static CorrectConfig getInstance() {
        if (CorrectConfig.instance == null) {
            synchronized (CorrectConfig.lock) {
                if (CorrectConfig.instance == null) {
                    try {
                        CorrectConfig.instance = new CorrectConfig();
                    } catch (Exception e) {
                        // TODO Auto-generated catch block
                        CorrectConfig.instance = null;
                        CorrectConfig.LOGGER.error("CorrectConfig instantiation failure...", e);
                    }
                }
            }
        }
        return CorrectConfig.instance;
    }

    /**
     * 获取配置资源信息
     *
     * @return 配置资源信息
     */
    public Properties getConfig() {
        return config;
    }

    public String getConfig(String key, String defaultValue) {
        return this.config.getProperty(key, defaultValue).trim();
    }

}
