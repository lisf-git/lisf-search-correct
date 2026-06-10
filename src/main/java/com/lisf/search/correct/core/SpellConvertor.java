package com.lisf.search.correct.core;

import com.lisf.search.correct.comparator.ChineseSpellComparator;
import com.lisf.search.correct.pojo.ChineseSpellObject;
import com.lisf.search.correct.util.CorrectConfig;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.util.common.FileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;

/**
 * 拼音转换器。
 *
 * @author lisf
 */
public class SpellConvertor {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(SpellConvertor.class);

    /**
     * 拼音转换器的实例
     */
    private static SpellConvertor instance = new SpellConvertor();

    /**
     * 拼音转换器获取实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 配置信息
     */
    private CorrectConfig config = null;

    /**
     * 按简拼分组后再按汉字在知识库模型中出现次数降序排序后的汉字列表
     */
    private char[][] chinese = null;

    /**
     * 按简拼分组后再按汉字在知识库模型中出现次数降序排序后的汉字拼音列表
     */
    private char[][][] spell = null;

    /**
     * 构造方法
     */
    private SpellConvertor() {
        this.config = CorrectConfig.getInstance();
        this.chinese = new char[26][];
        this.spell = new char[26][][];
        this.load(SpellConvertor.class.getClassLoader().getResourceAsStream(this.config.getConfig("config.erudite.spell.path", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SPELL_PATH)), this.config.getConfig("data.charset", CorrectConstants.DEFAULT_DATA_CHARSET), this.loadChinesesetFrequency(new StringBuilder(FileUtil.dirPathStandard(this.config.getConfig("config.erudite.model.path", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_PATH))).append(this.config.getConfig("config.erudite.model.character.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_CHARACTER_NAME)).toString()));
    }

    /**
     * 加载在知识库模型中出现过的汉字字符集。
     *
     * @param path 在知识库模型中出现过的汉字字符集文件路径
     */
    private Map<Character, Integer> loadChinesesetFrequency(String path) {
        Map<Character, Integer> characterFrequencyMap = new HashMap<Character, Integer>();
        try {
            FileInputStream in = new FileInputStream(path);
            byte[] bytes = new byte[4];
            in.read(bytes);
            ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
            int size = byteBuffer.getInt();
            byteBuffer.clear();
            bytes = new byte[size * 6];
            in.read(bytes);
            in.close();
            byteBuffer = ByteBuffer.wrap(bytes);
            int i = 0;
            while (i++ < size) {
                characterFrequencyMap.put(Character.valueOf(byteBuffer.getChar()), Integer.valueOf(byteBuffer.getInt()));
            }
            byteBuffer.clear();
            byteBuffer = null;
            in = null;
        } catch (IOException e) {
            SpellConvertor.LOGGER.error(e.getMessage(), e);
        }
        return characterFrequencyMap;
    }

    /**
     * 加载在知识库模型中出现过的汉字字符拼音。
     *
     * @param input               待加载的全部汉字配音数据输入流
     * @param charset             汉字配音数据输入流的字符集编码
     * @param chinesesetFrequency 在知识库模型中出现过的汉字字符集频率，用于对待加载的全部汉字配音数据进行过滤和排序
     */
    private void load(InputStream input, String charset, Map<Character, Integer> chinesesetFrequency) {
        Set<String> lines = new TreeSet<String>(CorrectConstants.STRING_COMPARATOR);
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(input, charset));
            String line = in.readLine();
            while (line != null) {
                line = CorrectConstants.START_SPACE_REGEX.matcher(CorrectConstants.END_SPACE_REGEX.matcher(line.trim().toLowerCase()).replaceAll("")).replaceAll("");
                if (line.length() > 0 && !line.startsWith("#") && !line.equals("null") && !lines.contains(line)) {
                    lines.add(line);
                }
                line = in.readLine();
            }
            in.close();
            in = null;
        } catch (UnsupportedEncodingException e) {
            SpellConvertor.LOGGER.error(e.getMessage(), e);
        } catch (IOException e) {
            SpellConvertor.LOGGER.error(e.getMessage(), e);
        }
        char lastFirstSpell = '\u0000';
        Iterator<String> lineIterator = lines.iterator();
        ChineseSpellComparator chineseSpellComparator = new ChineseSpellComparator();
        List<ChineseSpellObject> chineseSpellList = new ArrayList<ChineseSpellObject>();
        while (lineIterator.hasNext()) {
            String[] infos = CorrectConstants.COMMA_REGEX.split(lineIterator.next(), 0);
            if (infos.length >= 3) {
                char chinese = infos[1].charAt(0);
                Integer frequency = chinesesetFrequency.get(Character.valueOf(chinese));
                if (frequency != null) {
                    char currFirstSpell = infos[0].charAt(0);
                    if (lastFirstSpell == '\u0000') {
                        lastFirstSpell = currFirstSpell;
                    } else if (lastFirstSpell != currFirstSpell) {
                        Collections.sort(chineseSpellList, chineseSpellComparator);
                        int i = 0;
                        int size = chineseSpellList.size();
                        int index = lastFirstSpell - 97;
                        this.chinese[index] = new char[size];
                        this.spell[index] = new char[size][];
                        while (i < size) {
                            ChineseSpellObject chineseSpell = chineseSpellList.get(i);
                            this.chinese[index][i] = chineseSpell.getChinese();
                            this.spell[index][i++] = chineseSpell.getSpell().toCharArray();
                        }
                        chineseSpellList.clear();
                        lastFirstSpell = currFirstSpell;
                    }
                    chineseSpellList.add(new ChineseSpellObject(chinese, new StringBuilder(infos[2]).append('\t').toString(), frequency.intValue()));
                }
            }
        }
        chinesesetFrequency.clear();
        chinesesetFrequency = null;
        if (lastFirstSpell != '\u0000') {
            Collections.sort(chineseSpellList, chineseSpellComparator);
            int i = 0;
            int size = chineseSpellList.size();
            int index = lastFirstSpell - 97;
            this.chinese[index] = new char[size];
            this.spell[index] = new char[size][];
            while (i < size) {
                ChineseSpellObject chineseSpell = chineseSpellList.get(i);
                this.chinese[index][i] = chineseSpell.getChinese();
                this.spell[index][i++] = chineseSpell.getSpell().toCharArray();
            }
            chineseSpellList.clear();
        }
        chineseSpellList = null;
    }

    /**
     * 获取拼音转换器实例
     *
     * @return 拼音转换器实例
     */
    public static SpellConvertor getInstance() {
        if (SpellConvertor.instance == null) {
            synchronized (SpellConvertor.lock) {
                if (SpellConvertor.instance == null) {
                    SpellConvertor.instance = new SpellConvertor();
                }
            }
        }
        return SpellConvertor.instance;
    }

    /**
     * 获取指定简拼的汉字列表。
     *
     * @param index 指定简拼所在索引位置
     * @return 指定简拼的汉字列表
     */
    public char[] getChineses(int index) {
        char[] chineses = this.chinese[index];
        if (chineses != null) {
            return chineses;
        }
        return CorrectConstants.ONE_DIMENSIONAL_CHAR_ARRAY_EMPTY;
    }

    /**
     * 获取指定简拼的汉字拼音列表。
     *
     * @param index 指定简拼所在索引位置
     * @return 指定简拼的汉字拼音列表
     */
    public char[][] getSpells(int index) {
        char[][] spells = this.spell[index];
        if (spells != null) {
            return spells;
        }
        return CorrectConstants.TOW_DIMENSIONAL_CHAR_ARRAY_EMPTY;
    }

}