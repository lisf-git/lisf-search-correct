package com.lisf.search.correct.core;

import com.lisf.search.aer.util.AreaConfig;
import com.lisf.search.aer.util.AreaConstants;
import com.lisf.search.correct.pojo.CandidateSample;
import com.lisf.search.correct.pojo.LexiconMatchedType;
import com.lisf.search.correct.util.CorrectConfig;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.util.common.FileUtil;
import com.lisf.search.util.common.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.*;
import java.util.Map.Entry;

/**
 * 词典
 *
 * @author lisf
 */
public class Lexicon {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(Lexicon.class);

    /**
     * 词典的实例
     */
    private static Lexicon instance = null;

    /**
     * 词典获取实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 配置信息
     */
    private CorrectConfig config = null;

    /**
     * 国家级行政区默认编码
     */
    private String defaultCountryAdcode = null;

    /**
     * 不需要纠错的数据集合
     */
    private Set<String> right = null;

    /**
     * 形近字数据集合
     */
    private Map<String, Integer> similarity = null;

    /**
     * 精确词典匹配集合
     */
    private Map<String, Map<String, List<CandidateSample>>> uniqueLexicon = null;

    /**
     * 模糊词典匹配集合
     */
    private Map<String, Map<String, String[]>> fuzzyLexicon = null;

    /**
     * 构造方法
     */
    private Lexicon() {
        this.config = CorrectConfig.getInstance();
        this.defaultCountryAdcode = AreaConfig.getInstance().getConfig().getProperty("config.default.country.adcode", AreaConstants.DEFAULT_COUNTRY_DEFAULT_ADCODE);
        this.right = new HashSet<String>();
        this.similarity = new HashMap<String, Integer>();
        this.uniqueLexicon = new HashMap<String, Map<String, List<CandidateSample>>>();
        this.fuzzyLexicon = new HashMap<String, Map<String, String[]>>();
        this.load(this.config.getConfig("config.correct.path", CorrectConstants.DEFAULT_CONFIG_CORRECT_PATH), this.config.getConfig("data.charset", CorrectConstants.DEFAULT_DATA_CHARSET));
    }

    /**
     * 加载全部词典数据。
     *
     * @param path    全部词典数据文件所在父目录的路径
     * @param charset 字符集编码
     */
    private void load(String path, String charset) {
        StringBuilder currPath = new StringBuilder(FileUtil.dirPathStandard(path));
        int lenght = currPath.length();
        File file = new File(currPath.append("right.txt").toString());
        if (file.exists()) {
            this.loadRight(file, charset);
        }
        currPath.delete(lenght, currPath.length());
        file = new File(currPath.append("similarity.txt").toString());
        if (file.exists()) {
            this.loadSimilarity(file, charset);
        }
        currPath.delete(lenght, currPath.length());
        file = new File(currPath.append("lexicon").append(File.separator).toString());
        if (file.exists()) {
            this.loadLexicon(file.listFiles(), charset);
        }
        currPath.delete(0, currPath.length());
    }

    /**
     * 加载词典匹配数据集合。
     *
     * @param files   词典匹配数据文件列表
     * @param charset 字符集编码
     */
    private void loadLexicon(File[] files, String charset) {
        int i = 0;
        int length = files.length;
        while (i < length) {
            this.loadLexicon(files[i++], charset);
        }
    }

    /**
     * 加载词典匹配数据集合。
     *
     * @param file    词典匹配数据文件
     * @param charset 字符集编码
     */
    private void loadLexicon(File file, String charset) {
        Map<String, String[]> fuzzyMap = new HashMap<String, String[]>();
        String key = file.getName().replace(".txt", "");
        this.fuzzyLexicon.put(key, fuzzyMap);
        Map<String, List<CandidateSample>> uniqueMap = new HashMap<String, List<CandidateSample>>();
        this.uniqueLexicon.put(key, uniqueMap);
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), charset));
            String line = in.readLine();
            while (line != null) {
                if (!line.startsWith("#")) {
                    line = StringUtil.toSingleByteCharacter(StringUtil.toSimplifiedChinese(line).toLowerCase()).trim();
                    if (!StringUtil.isEmpty(line)) {
                        String[] items = CorrectConstants.EQUAL_REGEX.split(line, 0);
                        if (items != null && items.length >= 3) {
                            String[] answers = CorrectConstants.SEMICOLON_REGEX.split(items[1], 0);
                            if (answers != null) {
                                int length = answers.length;
                                if (length >= 1) {
                                    if (LexiconMatchedType.FUZZY_MATCH.getName().toLowerCase().equals(items[2])) {
                                        fuzzyMap.put(items[0], answers);
                                    } else {
                                        int i = 0;
                                        List<CandidateSample> candidateSamples = new ArrayList<CandidateSample>();
                                        while (i < length) {
                                            candidateSamples.add(new CandidateSample(answers[i++], key, 1.00D));
                                        }
                                        uniqueMap.put(items[0], candidateSamples);
                                    }
                                }
                            }
                        }
                    }
                }
                line = in.readLine();
            }
            in.close();
            in = null;
        } catch (UnsupportedEncodingException e) {
            Lexicon.LOGGER.error(e.getMessage(), e);
        } catch (FileNotFoundException e) {
            Lexicon.LOGGER.error(e.getMessage(), e);
        } catch (IOException e) {
            Lexicon.LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 加载形近字数据集合。
     *
     * @param file    形近字数据文件
     * @param charset 字符集编码
     */
    private void loadSimilarity(File file, String charset) {
        int i = 0;
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), charset));
            String line = in.readLine();
            while (line != null) {
                if (!line.startsWith("#")) {
                    line = line.toLowerCase().trim();
                    if (!StringUtil.isEmpty(line)) {
                        String[] items = CorrectConstants.COMMA_REGEX.split(line, 0);
                        if (items != null) {
                            int j = 0;
                            int length = items.length;
                            Integer value = Integer.valueOf(i++);
                            while (j < length) {
                                this.similarity.put(items[j++], value);
                            }
                        }
                    }
                }
                line = in.readLine();
            }
            in.close();
            in = null;
        } catch (UnsupportedEncodingException e) {
            Lexicon.LOGGER.error(e.getMessage(), e);
        } catch (FileNotFoundException e) {
            Lexicon.LOGGER.error(e.getMessage(), e);
        } catch (IOException e) {
            Lexicon.LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 加载不需要纠错的数据集合。
     *
     * @param file    不需要纠错的数据文件
     * @param charset 字符集编码
     */
    private void loadRight(File file, String charset) {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), charset));
            String line = in.readLine();
            while (line != null) {
                if (!line.startsWith("#")) {
                    line = StringUtil.toSingleByteCharacter(StringUtil.toSimplifiedChinese(line).toLowerCase()).trim();
                    if (!StringUtil.isEmpty(line) && !this.right.contains(line)) {
                        this.right.add(line);
                    }
                }
                line = in.readLine();
            }
            in.close();
            in = null;
        } catch (UnsupportedEncodingException e) {
            Lexicon.LOGGER.error(e.getMessage(), e);
        } catch (FileNotFoundException e) {
            Lexicon.LOGGER.error(e.getMessage(), e);
        } catch (IOException e) {
            Lexicon.LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 获取词典实例
     *
     * @return 词典实例
     */
    public static Lexicon getInstance() {
        if (Lexicon.instance == null) {
            synchronized (Lexicon.lock) {
                if (Lexicon.instance == null) {
                    Lexicon.instance = new Lexicon();
                }
            }
        }
        return Lexicon.instance;
    }

    /**
     * 判断给定输入文本是否是需要纠错。
     *
     * @param text 给定的输入文本
     * @return 输入文本是否是需要纠错，true为不需要纠错、false为需要纠错。
     */
    public boolean isRight(String text) {
        return right.contains(text);
    }

    /**
     * 使用纠错词典对给定输入文本进行纠错。
     *
     * @param text   给定的输入文本
     * @param adcode 给定输入文本所属行政区划的编码
     * @param unique 精确词典匹配集合
     * @param fuzzy  模糊词典匹配集合
     * @return 纠错结果候选样本列表
     */
    private List<CandidateSample> correct(String text, String adcode, Map<String, List<CandidateSample>> unique, Map<String, String[]> fuzzy) {
        List<CandidateSample> answer = null;
        if (unique != null) {
            answer = unique.get(text);
        }
        if (answer != null && answer.size() >= 1) {
            return answer;
        } else {
            if (fuzzy != null) {
                Iterator<Entry<String, String[]>> correctIterator = fuzzy.entrySet().iterator();
                Set<String> samples = new HashSet<String>();
                if (correctIterator.hasNext()) {
                    Entry<String, String[]> correctEntry = correctIterator.next();
                    String key = correctEntry.getKey();
                    String[] values = correctEntry.getValue();
                    int i = 0;
                    int length = values.length;
                    while (i < length) {
                        samples.add(text.replace(key, values[i++]));
                    }
                    int size = samples.size();
                    if (size >= 1) {
                        while (correctIterator.hasNext()) {
                            correctEntry = correctIterator.next();
                            key = correctEntry.getKey();
                            values = correctEntry.getValue();
                            length = values.length;
                            if (length >= 1) {
                                i = 0;
                                String value = values[i++];
                                Set<String> intros = new HashSet<String>();
                                intros.addAll(samples);
                                samples.clear();
                                Iterator<String> iterator = intros.iterator();
                                while (iterator.hasNext()) {
                                    samples.add(iterator.next().replace(key, value));
                                }
                                while (i < length) {
                                    value = values[i++];
                                    iterator = intros.iterator();
                                    while (iterator.hasNext()) {
                                        samples.add(iterator.next().replace(key, value));
                                    }
                                }
                                intros.clear();
                                intros = null;
                            }
                        }
                    }
                }
                samples.remove(text);
                answer = new ArrayList<CandidateSample>(samples.size());
                Iterator<String> iterator = samples.iterator();
                while (iterator.hasNext()) {
                    answer.add(new CandidateSample(iterator.next(), adcode, 1.00D));
                }
                return answer;
            }
            return new ArrayList<CandidateSample>(0);
        }
    }

    /**
     * 使用纠错词典对给定输入文本进行纠错。
     *
     * @param text   给定的输入文本
     * @param adcode 给定输入文本所属行政区划的编码
     * @return 纠错结果候选样本列表
     */
    public List<CandidateSample> correct(String text, String adcode) {
        if (!StringUtil.isEmpty(adcode)) {
            List<CandidateSample> result = this.correct(text, adcode, this.uniqueLexicon.get(adcode), this.fuzzyLexicon.get(adcode));
            if (result != null && result.size() > 0) {
                return result;
            }
        }
        if (!this.defaultCountryAdcode.equals(adcode)) {
            List<CandidateSample> result = this.correct(text, this.defaultCountryAdcode, this.uniqueLexicon.get(this.defaultCountryAdcode), this.fuzzyLexicon.get(this.defaultCountryAdcode));
            if (result != null && result.size() > 0) {
                return result;
            }
        }
        return new ArrayList<CandidateSample>();
    }

    /**
     * 判断给定的两个汉字字符是否是形近字。
     *
     * @param one 给定的汉字字符
     * @param two 给定的汉字字符
     * @return 给定的两个汉字字符是否是形近字，true为是形近字、false为不是形近字。
     */
    public boolean isSimilarity(char one, char two) {
        Integer oneTag = this.similarity.get(String.valueOf(one));
        if (oneTag == null) {
            return false;
        }
        Integer twoTag = this.similarity.get(String.valueOf(two));
        if (twoTag == null) {
            return false;
        }
        return oneTag.intValue() == twoTag.intValue();
    }

    /**
     * 判断给定的两个输入文本中是否含有形近字。
     *
     * @param one 给定的输入文本
     * @param two 给定的输入文本
     * @return 给定的两个输入文本中是否含有形近字，true为含有形近字、false为不含有形近字。
     */
    public boolean isSimilar(String one, String two) {
        int oneLength = one.length();
        int twoLength = two.length();
        if (oneLength != twoLength) {
            return false;
        }
        boolean containSimilarity = false;
        int i = 0;
        while (i < oneLength) {
            char oneChar = one.charAt(i);
            char twoChar = two.charAt(i++);
            if (oneChar != twoChar) {
                if (this.isSimilarity(oneChar, twoChar)) {
                    if (!containSimilarity) {
                        containSimilarity = true;
                    }
                } else {
                    return false;
                }
            }
        }
        if (!containSimilarity) {
            return false;
        }
        return true;
    }

}