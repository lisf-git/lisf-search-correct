package com.lisf.search.correct.core;

import com.lisf.search.correct.util.CorrectConfig;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.util.common.FileUtil;
import com.lisf.search.util.common.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

/**
 * 汉语拼音拼写器
 *
 * @author lisf
 */
public class Speller {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(Speller.class);

    /**
     * 汉语拼音拼写器的实例
     */
    private static Speller instance = null;

    /**
     * 汉语拼音拼写器获取实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 全部汉语拼音拼写以及对应简拼的集合
     */
    private Map<String, String> spell2Icoacs = null;

    /**
     * 构造方法
     */
    private Speller() {
        CorrectConfig config = CorrectConfig.getInstance();
        this.spell2Icoacs = new HashMap<String, String>();
        this.load(config.getConfig("config.correct.path", CorrectConstants.DEFAULT_CONFIG_CORRECT_PATH),
                config.getConfig("data.charset", CorrectConstants.DEFAULT_DATA_CHARSET));
    }

    /**
     * 加载全部汉语拼音的拼写以及对应简拼。
     *
     * @param path    全部汉语拼音拼写以及对应简拼文件所在父目录的路径
     * @param charset 字符集编码
     */
    private void load(String path, String charset) {
        StringBuilder currPath = new StringBuilder(FileUtil.dirPathStandard(path));
        File file = new File(currPath.append("spell.txt").toString());
        if (file.exists()) {
            this.load(file, charset);
        }
        currPath.delete(0, currPath.length());
    }

    /**
     * 加载全部汉语拼音的拼写以及对应简拼。
     *
     * @param file    全部汉语拼音拼写以及对应简拼文件
     * @param charset 字符集编码
     */
    private void load(File file, String charset) {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), charset));
            String line = in.readLine();
            while (line != null) {
                if (!line.startsWith("#")) {
                    line = line.toLowerCase().trim();
                    String[] items = CorrectConstants.COMMA_REGEX.split(line, 0);
                    if (items != null && items.length >= 2) {
                        this.spell2Icoacs.put(items[0], items[1]);
                    }
                }
                line = in.readLine();
            }
            in.close();
            in = null;
        } catch (UnsupportedEncodingException e) {
            Speller.LOGGER.error(e.getMessage(), e);
        } catch (FileNotFoundException e) {
            Speller.LOGGER.error(e.getMessage(), e);
        } catch (IOException e) {
            Speller.LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 获取汉语拼音拼写器实例。
     *
     * @return 汉语拼音拼写器实例
     */
    public static Speller getInstance() {
        if (Speller.instance == null) {
            synchronized (Speller.lock) {
                if (Speller.instance == null) {
                    Speller.instance = new Speller();
                }
            }
        }
        return Speller.instance;
    }

    /**
     * 获取指定汉语拼音的简拼。
     *
     * @param spell 指定的汉语拼音
     * @return 指定汉语拼音的简拼
     */
    public String getIcoacs(String spell) {
        return this.spell2Icoacs.get(spell);
    }

    /**
     * 判断给定拼写是否是合法的汉语拼音拼写。
     *
     * @param text 给定的拼写
     * @return 给定拼写是否是合法，true为合法汉语拼音拼写、false为非法汉语拼音拼写。
     */
    public boolean isSpell(String text) {
        return !StringUtil.isEmpty(this.spell2Icoacs.get(text));
    }

}