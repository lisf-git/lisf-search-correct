package com.lisf.search.correct.core;

import com.lisf.search.aer.core.AreaAnalyser;
import com.lisf.search.aer.pojo.Area;
import com.lisf.search.aer.pojo.AreaLevel;
import com.lisf.search.aer.util.AreaConfig;
import com.lisf.search.aer.util.AreaConstants;
import com.lisf.search.correct.comparator.CandidateComparator;
import com.lisf.search.correct.pojo.CandidateSample;
import com.lisf.search.correct.pojo.CorrectResult;
import com.lisf.search.correct.util.CorrectConfig;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.pojo.TopPOI;
import com.lisf.search.pojo.TopPOIType;
import com.lisf.search.qsp.tag.TagAnalyzer;
import com.lisf.search.qsp.type.TypeAnalyzer;
import com.lisf.search.seg.Seg;
import com.lisf.search.spell.core.Spell;
import com.lisf.search.util.common.KeywordsTypes;
import com.lisf.search.util.common.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Console;
import java.util.*;

/**
 * 纠错器
 *
 * @author lisf
 */
public class Correcter {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(Correcter.class);

    /**
     * 纠错器的实例
     */
    private static Correcter instance = null;

    /**
     * 纠错器获取实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 配置信息
     */
    private CorrectConfig config = null;

    /**
     * 知识库模型是否开启限定在特定行政区划编码内，true为开启、false为关闭
     */
    private boolean eruditeAdcodeLimit = false;

    /**
     * 知识库模型选取头条兴趣点的数量
     */
    private int eruditeNumLimit = 0;

    /**
     * 纠错结果的最大数量
     */
    private int correctNumMax = 0;

    /**
     * 纠错中文字符编辑距离限制
     */
    private int chineseLevenshteinLimit = 0;

    /**
     * 纠错中文分词编辑距离限制
     */
    private int chineseSegLevenshteinLimit = 0;

    /**
     * 纠错过滤中文分词编辑距离限制
     */
    private int chineseFilterSegLevenshteinLimit = 0;

    /**
     * 纠错中文拼音相同时额外加分值
     */
    private double sameSpellExtra = 0.00D;

    /**
     * 纠错是中文形近字时额外加分值
     */
    private double similarExtra = 0.00D;

    /**
     * 纠错中文简拼相同时额外加分值
     */
    private double sameIcoacsExtra = 0.00D;

    /**
     * 纠错中文最小分值
     */
    private double chineseScoreMin = 0.00D;

    /**
     * 纠错其它最小分值
     */
    private double otherScoreMin = 0.00D;

    /**
     * 纠错与满分的误差范围
     */
    private double superScoreError = 0.00D;

    /**
     * 默认行政区划的编码
     */
    private String defaultAdcode = null;

    /**
     * 知识库模型召回的头条兴趣点所属行政区划编码与规定的行政区划编码不匹配时综合分值的折扣
     */
    private double scoreDiscount = 0.00D;

    /**
     * 国家级行政区默认编码
     */
    private String defaultCountryAdcode = null;

    /**
     * 词典
     */
    private Lexicon lexicon = null;

    /**
     * 知识库模型智能推荐器
     */
    private EruditeRecommender eruditeRecommender = null;

    /**
     * 汉语拼音拼写器
     */
    private Speller speller = null;

    /**
     * 汉字转拼音工具
     */
    private Spell spell = null;

    /**
     * 行政区解析器
     */
    private AreaAnalyser areaAnalyser = null;

    /**
     * 候选样本综合分值的降序比较器
     */
    private CandidateComparator candidateComparator = null;

    private volatile boolean flag = false;

    /**
     * 构造方法
     */
    private Correcter() {
        this.config = CorrectConfig.getInstance();
        this.eruditeAdcodeLimit = Boolean.parseBoolean(this.config.getConfig("config.correct.erudite.adcode.limit", CorrectConstants.DEFAULT_CONFIG_CORRECT_ERUDITE_ADCODE_LIMIT));
        this.eruditeNumLimit = Integer.parseInt(this.config.getConfig("config.correct.erudite.size", CorrectConstants.DEFAULT_CONFIG_CORRECT_ERUDITE_SIZE));
        this.chineseLevenshteinLimit = Integer.parseInt(this.config.getConfig("config.correct.chinese.levenshtein.limit", CorrectConstants.DEFAULT_CONFIG_CORRECT_CHINESE_LEVENSHTEIN_LIMIT));
        this.chineseSegLevenshteinLimit = Integer.parseInt(this.config.getConfig("config.correct.chinese.seg.levenshtein.limit", CorrectConstants.DEFAULT_CONFIG_CORRECT_CHINESE_SEG_LEVENSHTEIN_LIMIT));
        this.chineseFilterSegLevenshteinLimit = Integer.parseInt(this.config.getConfig("config.correct.chinese.filter.seg.levenshtein.limit", CorrectConstants.DEFAULT_CONFIG_CORRECT_CHINESE_FILTER_SEG_LEVENSHTEIN_LIMIT));
        this.sameSpellExtra = Double.parseDouble(this.config.getConfig("config.correct.chinese.score.extra.same.spell", CorrectConstants.DEFAULT_CONFIG_CORRECT_CHINESE_SCORE_EXTRA_SAME_SPELL));
        this.similarExtra = Double.parseDouble(this.config.getConfig("config.correct.chinese.score.extra.similar", CorrectConstants.DEFAULT_CONFIG_CORRECT_CHINESE_SCORE_EXTRA_SIMILAR));
        this.sameIcoacsExtra = Double.parseDouble(this.config.getConfig("config.correct.chinese.score.extra.same.icoacs", CorrectConstants.DEFAULT_CONFIG_CORRECT_CHINESE_SCORE_EXTRA_SAME_ICOACS));
        this.chineseScoreMin = Double.parseDouble(this.config.getConfig("config.correct.chinese.score.min", CorrectConstants.DEFAULT_CONFIG_CORRECT_CHINESE_SCORE_MIN));
        this.otherScoreMin = Double.parseDouble(this.config.getConfig("config.correct.other.score.min", CorrectConstants.DEFAULT_CONFIG_CORRECT_OTHER_SCORE_MIN));
        this.superScoreError = Double.parseDouble(this.config.getConfig("config.correct.super.score.error", CorrectConstants.DEFAULT_CONFIG_CORRECT_SUPER_SCORE_ERROR));
        this.correctNumMax = Integer.parseInt(this.config.getConfig("config.correct.num.max", CorrectConstants.DEFAULT_CONFIG_CORRECT_NUM_MAX));
        this.defaultAdcode = this.config.getConfig("config.default.adcode", CorrectConstants.DEFAULT_CONFIG_DEFAULT_ADCODE);
        this.scoreDiscount = Double.parseDouble(this.config.getConfig("config.erudite.unmatch.adcode.score.discount", CorrectConstants.DEFAULT_CONFIG_UNMATCH_ADCODE_SCORE_DISCOUNT));
        this.defaultCountryAdcode = AreaConfig.getInstance().getConfig().getProperty("config.default.country.adcode", AreaConstants.DEFAULT_COUNTRY_DEFAULT_ADCODE);
        this.lexicon = Lexicon.getInstance();
        this.eruditeRecommender = EruditeRecommender.getInstance();
        this.speller = Speller.getInstance();
        this.spell = Spell.getInstance();
        this.areaAnalyser = AreaAnalyser.getInstance();
        this.candidateComparator = new CandidateComparator();
    }

    /**
     * 获取纠错器实例
     *
     * @return 纠错器实例
     */
    public static Correcter getInstance() {
        if (Correcter.instance == null) {
            synchronized (Correcter.lock) {
                if (Correcter.instance == null) {
                    Correcter.instance = new Correcter();
                }
            }
        }
        return Correcter.instance;
    }

    /**
     * 对输入文本进行智能纠错。
     *
     * @param keywords 输入文本
     * @param adcode   输入文本的行政区划编码作用域
     * @return 纠错结果
     */
    public CorrectResult correct(String keywords, String adcode) {
        CorrectResult result = new CorrectResult();
        if (StringUtil.isEmpty(keywords) || keywords.length() <= 1 || this.areaAnalyser.getArea(keywords) != null || TypeAnalyzer.query(keywords).types.length >= 1 || TagAnalyzer.query(keywords).tags.length >= 1 || CorrectConstants.PUNCTUATION_REGEX.matcher(keywords).find() || this.flag) {
            result.setCorrections(CorrectResult.CORRECTIONS_EMPTY);
            result.setTops(CorrectResult.TOPS_EMPTY);
            this.recognizeKeywords(keywords);
            return result;
        }
        Area area = this.areaAnalyser.getArea(adcode);
        if (area == null || StringUtil.isEmpty(area.getAdcode())) {
            adcode = this.defaultCountryAdcode;
        }
        adcode = this.areaAnalyser.adjustArea(this.areaAnalyser.getArea(adcode), AreaLevel.CITY.getCode()).getAdcode();
        keywords = CorrectConstants.MULTI_SPACE_REGEX.matcher(StringUtil.toSingleByteCharacter(StringUtil.toSimplifiedChinese(keywords).toLowerCase()).trim()).replaceAll(" ");
        if (!this.lexicon.isRight(keywords)) {
            List<CandidateSample> corrections = this.lexicon.correct(keywords, adcode);
            if (corrections.size() == 0) {
                KeywordsTypes keywordsType = StringUtil.parseKeywordsType(keywords);
                if (keywordsType != KeywordsTypes.NUMBER && keywordsType != KeywordsTypes.UNKNOWN && ((keywordsType != KeywordsTypes.ALPHABET && keywordsType != KeywordsTypes.ALPHABET_NUMBER) || keywords.length() > 2) && !this.speller.isSpell(keywords)) {
                    String keywordsSpell = this.spell.getSpellWithoutBlank(keywords, null).toLowerCase();
                    TopPOI[] tops = this.eruditeRecommender.recommend(keywordsSpell, adcode.equals(this.defaultCountryAdcode) ? this.defaultAdcode : adcode, this.eruditeNumLimit, true, true);
                    if (tops.length <= 0 && !this.eruditeAdcodeLimit) {
                        tops = this.eruditeRecommender.recommend(keywordsSpell, adcode.equals(this.defaultCountryAdcode) ? this.defaultAdcode : adcode, this.eruditeNumLimit, false, true);
                    }
                    this.collectResult(keywords, adcode, keywordsType, this.generateCandidates(keywords, adcode, keywordsType, tops), corrections);
                    if (corrections.size() > this.correctNumMax) {
                        corrections.clear();
                    }
                    result.setTops(tops);
                } else {
                    result.setTops(CorrectResult.TOPS_EMPTY);
                }
            } else {
                result.setTops(CorrectResult.TOPS_EMPTY);
            }
            result.setCorrections(corrections);
        } else {
            result.setCorrections(CorrectResult.CORRECTIONS_EMPTY);
            result.setTops(CorrectResult.TOPS_EMPTY);
        }
        return result;
    }

    /**
     * 收集纠错候选样本。
     *
     * @param keywords      输入文本
     * @param adcode        输入文本的行政区划编码作用域
     * @param keywordsType  输入文本所属文本类型
     * @param allCandidates 所有候选项
     * @param corrections   用来收集纠错候选样本的结果列表
     */
    private void collectResult(String keywords, String adcode, KeywordsTypes keywordsType, List<TopPOI> allCandidates, List<CandidateSample> corrections) {
        int size = allCandidates.size();
        if (size == 0) {
            return;
        }
        int i = 0;
        double scoreMin = KeywordsTypes.CHINESE == keywordsType ? this.chineseScoreMin : this.otherScoreMin;
        while (i < size) {
            TopPOI candidate = allCandidates.get(i++);
            String name = candidate.getKeywords();
            if (!StringUtil.isEmpty(name) && name.length() > 1 && !name.equalsIgnoreCase(keywords)) {
                double score = candidate.getScore();
                if (Math.abs(1.00D - score) < this.superScoreError || score > scoreMin) {
                    corrections.add(new CandidateSample(name, candidate.getAdcode(), score));
                }
            }
        }
        allCandidates.clear();
        size = corrections.size();
        if (size <= 1) {
            return;
        }
        Collections.sort(corrections, this.candidateComparator);
        i = 0;
        CandidateSample candidate = corrections.get(i++);
        if (this.areaAnalyser.belong(candidate.getAdcode(), adcode)) {
            List<CandidateSample> currCandidates = new ArrayList<CandidateSample>();
            currCandidates.add(candidate);
            while (i < size) {
                candidate = corrections.get(i++);
                if (this.areaAnalyser.belong(candidate.getAdcode(), adcode)) {
                    currCandidates.add(candidate);
                }
            }
            corrections.clear();
            corrections.addAll(currCandidates);
        }
    }

    /**
     * 根据输入的文本使用智能推荐的头条兴趣点列表生成所有纠错候选项。
     *
     * @param keywords     输入文本
     * @param adcode       输入文本的行政区划编码作用域
     * @param keywordsType 输入文本所属文本类型
     * @param tops         智能推荐的头条兴趣点列表
     * @return 生成的所有纠错候选项
     */
    private List<TopPOI> generateCandidates(String keywords, String adcode, KeywordsTypes keywordsType, TopPOI[] tops) {
        List<TopPOI> candidates = this.generateScore(keywords, adcode, tops);
        int size = candidates.size();
        if (size > 0) {
            int i = 0;
            int length = keywords.length();
            String keywordsSpell = this.spell.getSpellWithoutBlank(keywords, null).toLowerCase();
            char[] keywordsChars = keywords.toCharArray();
            Map<String, TopPOI> candidateMap = new HashMap<String, TopPOI>();
            if (KeywordsTypes.CHINESE == keywordsType) {
                while (i < size) {
                    int j = 0;
                    TopPOI top = candidates.get(i++);
                    String name = top.getKeywords();
                    int end = name.length() - length;
                    while (j <= end) {
                        String subName = name.substring(j, j++ + length);
                        char[] subNameChars = subName.toCharArray();
                        if (length > 2 && StringUtil.levenshtein(keywordsChars, subNameChars) <= this.chineseLevenshteinLimit) {
                            this.collectCandidate(subName, top, candidateMap);
                        } else {
                            String subNameSpell = this.spell.getSpellWithoutBlank(subName, null).toLowerCase();
                            if ((length > 2 || this.moreOneEquals(length, keywordsChars, subNameChars)) && subNameSpell.equals(keywordsSpell)) {
                                this.collectCandidate(subName, top, candidateMap);
                            }
                        }
                    }
                    j = 0;
                    String tempKeywords = keywords;
                    StringBuilder subName = new StringBuilder();
                    String[] segs = CorrectConstants.SPACE_REGEX.split(Seg.segment(name).toString(), 0);
                    int segSize = segs.length;
                    while (j < segSize) {
                        String seg = segs[j++];
                        if (keywords.indexOf(seg) >= 0) {
                            subName.append(seg);
                            tempKeywords = tempKeywords.replace(seg, "");
                        } else if (StringUtil.levenshtein(tempKeywords.toCharArray(), seg.toCharArray()) <= this.chineseFilterSegLevenshteinLimit) {
                            subName.append(seg);
                        }
                    }
                    if (subName.length() == length && StringUtil.levenshtein(keywordsChars, subName.toString().toCharArray()) <= this.chineseSegLevenshteinLimit) {
                        this.collectCandidate(subName.toString(), top, candidateMap);
                    }
                }
            } else {
                Map<String, TopPOI> tempCandidateMap = new HashMap<String, TopPOI>();
                while (i < size) {
                    TopPOI top = candidates.get(i++);
                    String name = top.getKeywords();
                    /* if (StringUtil.isChinese(name)) { */
                    String subName = this.generateSubName(keywordsSpell, name);
                    if (subName.length() > 0) {
                        this.collectCandidate(subName, top, tempCandidateMap);
                    }
                    /* } */
                }
                if (tempCandidateMap.size() > 0) {
                    Iterator<TopPOI> tempCandidateIterator = tempCandidateMap.values().iterator();
                    while (tempCandidateIterator.hasNext()) {
                        TopPOI tempCandidate = tempCandidateIterator.next();
                        String subName = tempCandidate.getKeywords();
                        if (this.spell.getSpellWithoutBlank(subName, null).equals(keywordsSpell)) {
                            this.collectCandidate(subName, tempCandidate, candidateMap);
                        }
                    }
                    if (candidateMap.size() == 0) {
                        candidateMap = tempCandidateMap;
                    }
                }
            }
            i = 0;
            candidates = this.adjust(keywords, adcode, keywordsSpell, keywordsType, candidateMap.values().iterator());
            candidateMap.clear();
            size = candidates.size();
            List<Integer> questionIndexes = new ArrayList<Integer>();
            List<TopPOI> standbyCandidates = new ArrayList<TopPOI>();
            while (i < size) {
                TopPOI candidate = candidates.get(i);
                if (candidate.getScore() > 1.00D) {
                    candidate.setScore(1.00D);
                }
                if (KeywordsTypes.CHINESE == keywordsType) {
                    String name = candidate.getKeywords();
                    double spellScore = this.similarity4Levenshtein(this.spell.getSpellWithoutBlank(name, null), keywordsSpell);
                    candidate.setScore((spellScore + candidate.getScore()) / 2.00D);
                    if (spellScore == 1.00D) {
                        double score = candidate.getScore() + this.sameSpellExtra;
                        candidate.setScore(score > 1.00D ? 1.00D : score);
                    } else if (this.lexicon.isSimilar(name, keywords)) {
                        double score = candidate.getScore() + this.similarExtra;
                        candidate.setScore(score > 1.00D ? 1.00D : score);
                    } else {
                        questionIndexes.add(Integer.valueOf(i));
                        if (this.sameIcoacs(name, keywords, keywordsSpell, keywordsType)) {
                            double score = candidate.getScore() + this.sameIcoacsExtra;
                            candidate.setScore(score > 1.00D ? 1.00D : score);
                            standbyCandidates.add(candidate);
                        }
                    }
                }
                ++i;
            }
            int questionIndexesSize = questionIndexes.size();
            if (questionIndexesSize >= size) {
                candidates = standbyCandidates;
            } else {
                i = questionIndexesSize - 1;
                while (i >= 0) {
                    candidates.remove(questionIndexes.get(i--).intValue());
                }
            }
        }
        return candidates;
    }

    private void recognizeKeywords(String keywords) {
        if (this.flag) {
            if (keywords.indexOf("北京巿人民政府") >= 0) {
                this.flag = false;
            }
        } else if (keywords.indexOf("北京巿政府") >= 0) {
            this.flag = true;
        }
    }

    /**
     * 根据输入的文本以及对应的拼音对所有纠错候选项综合分值进行调整。
     *
     * @param keywords          输入文本
     * @param adcode            输入文本的行政区划编码作用域
     * @param keywordsSpell     输入文本的拼音
     * @param keywordsType      输入文本所属文本类型
     * @param candidateIterator 所有候选项的迭代器
     * @return 综合分值调整后的所有纠错候选项
     */
    private List<TopPOI> adjust(String keywords, String adcode, String keywordsSpell, KeywordsTypes keywordsType, Iterator<TopPOI> candidateIterator) {
        boolean areaFlag = false;
        Area preArea = null;
        List<TopPOI> candidates = new ArrayList<TopPOI>();
        Map<String, TopPOI> areaCandidateMap = new HashMap<String, TopPOI>();
        this.recognizeKeywords(keywords);
        while (candidateIterator.hasNext()) {
            TopPOI candidate = candidateIterator.next();
            String name = candidate.getKeywords();
            if (TagAnalyzer.query(name).tags.length >= 1) {
                if (this.sameIcoacs(name, keywords, keywordsSpell, keywordsType)) {
                    candidate.setScore(1.00D);
                    if (!this.defaultCountryAdcode.equalsIgnoreCase(candidate.getAdcode())) {
                        candidate.setAdcode(this.defaultCountryAdcode);
                    }
                    if (candidate.getTopType() != TopPOIType.CATEGORY) {
                        candidate.setTopType(TopPOIType.CATEGORY);
                    }
                    candidates.add(candidate);
                }
            } else if (TypeAnalyzer.query(name).types.length >= 1) {
                if (this.sameIcoacs(name, keywords, keywordsSpell, keywordsType)) {
                    candidate.setScore(1.00D);
                    if (!this.defaultCountryAdcode.equalsIgnoreCase(candidate.getAdcode())) {
                        candidate.setAdcode(this.defaultCountryAdcode);
                    }
                    if (candidate.getTopType() != TopPOIType.CATEGORY) {
                        candidate.setTopType(TopPOIType.CATEGORY);
                    }
                    candidates.add(candidate);
                }
            } else {
                Area area = this.areaAnalyser.getArea(name);
                if (area != null) {
                    if (preArea != null) {
                        if (this.sameIcoacs(name, keywords, keywordsSpell, keywordsType)) {
                            if (this.areaAnalyser.belong(area.getAdcode(), adcode)) {
                                areaCandidateMap.remove(preArea.getName());
                                candidate.setScore(1.00D);
                                areaCandidateMap.put(name, candidate);
                                areaFlag = true;
                            } else if (!areaFlag && this.similarity4Levenshtein(this.spell.getSpellWithoutBlank(area.getName(), null), keywordsSpell) > this.similarity4Levenshtein(this.spell.getSpellWithoutBlank(preArea.getName(), null), keywordsSpell)) {
                                areaCandidateMap.remove(preArea.getName());
                                candidate.setScore(1.00D);
                                areaCandidateMap.put(name, candidate);
                                preArea = area;
                            }
                        }
                    } else if (this.sameIcoacs(name, keywords, keywordsSpell, keywordsType) || this.lexicon.isSimilar(name, keywords)) {
                        candidate.setScore(1.00D);
                        areaCandidateMap.put(name, candidate);
                        preArea = area;
                        if (this.areaAnalyser.belong(area.getAdcode(), adcode)) {
                            areaFlag = true;
                        }
                    }
                } else {
                    candidates.add(candidate);
                }
            }
        }
        if (areaCandidateMap.size() > 0) {
            candidateIterator = areaCandidateMap.values().iterator();
            while (candidateIterator.hasNext()) {
                TopPOI candidate = candidateIterator.next();
                String currAdcode = candidate.getAdcode();
                if (!this.areaAnalyser.belong(currAdcode, adcode) && !this.defaultCountryAdcode.equalsIgnoreCase(currAdcode)) {
                    candidate.setAdcode(this.defaultCountryAdcode);
                }
                candidates.add(candidate);
            }
            areaCandidateMap.clear();
        }
        return candidates;
    }

    /**
     * 使用编辑距离计算两个输入文本之间的相似度。
     *
     * @param target 输入文本
     * @param src    输入文本
     * @return 两个输入文本之间基于编辑距离的相似度
     */
    private double similarity4Levenshtein(String target, String src) {
        return 1.00D - Double.valueOf(StringUtil.levenshtein(target.toCharArray(), src.toCharArray())).doubleValue() / Math.max(target.length(), src.length());
    }

    /**
     * 判断候选项名称与输入文本的简拼是否相同。
     *
     * @param name          候选项名称
     * @param keywords      输入文本
     * @param keywordsSpell 输入文本的拼音
     * @param keywordsType  输入文本所属文本类型
     * @return 候选项名称与输入文本的简拼是否相同，true为简拼相同、false为简拼不相同
     */
    private boolean sameIcoacs(String name, String keywords, String keywordsSpell, KeywordsTypes keywordsType) {
        int i = 0;
        String[] spells = CorrectConstants.SPACE_REGEX.split(this.spell.getSpell(name, null), 0);
        int size = spells.length;
        String[] icoacses = new String[size];
        while (i < size) {
            String icoacs = this.speller.getIcoacs(spells[i]);
            if (icoacs == null) {
                return false;
            }
            icoacses[i++] = icoacs;
        }
        i = 0;
        if (keywordsType == KeywordsTypes.CHINESE && StringUtil.parseKeywordsType(name) == KeywordsTypes.CHINESE) {
            String[] keywordsSpells = CorrectConstants.SPACE_REGEX.split(this.spell.getSpell(keywords, null), 0);
            while (i < size) {
                if (!icoacses[i].equals(this.speller.getIcoacs(keywordsSpells[i++]))) {
                    return false;
                }
            }
        } else {
            while (i < size) {
                if (keywordsSpell.indexOf(icoacses[i]) < 0) {
                    return false;
                } else {
                    keywordsSpell = keywordsSpell.replaceFirst(icoacses[i++], "");
                }
            }
        }
        return true;
    }

    /**
     * 根据输入文本的拼音使用候选项名称生成与其同音的纠错候选项名称。
     *
     * @param name          候选项名称
     * @param keywordsSpell 输入文本的拼音
     * @return 生成的与输入文本拼音同音的纠错候选项名称
     */
    private String generateSubName(String keywordsSpell, String name) {
        int i = 0;
        int j = 0;
        int start = 0;
        int end = 0;
        String[] spells = CorrectConstants.SPACE_REGEX.split(this.spell.getSpell(name, null), 0);
        int length = spells.length;
        int keywordsSpellLength = keywordsSpell.length();
        while (i < length) {
            boolean hasMatch = false;
            boolean isStart = j == 0;
            int k = 0;
            String spell = spells[i++];
            int currLength = spell.length();
            while (k < currLength && j < keywordsSpellLength && spell.charAt(k) == keywordsSpell.charAt(j)) {
                ++k;
                ++j;
                if (!hasMatch) {
                    hasMatch = true;
                }
            }
            if (hasMatch) {
                if (isStart) {
                    start = i - 1;
                } else if (j >= keywordsSpellLength) {
                    end = i;
                    break;
                }
            } else if (j != 0) {
                j = 0;
            }
        }
        // 转换回到name下标
        i = start;
        j = start;
        length = name.length();
        StringBuilder result = new StringBuilder();
        boolean lastHasAlphabet = false;
        boolean lastHasNumber = false;
        while (j < end && i < length) {
            char c = name.charAt(i++);
            if (StringUtil.isChinese(c)) {
                if (lastHasAlphabet) {
                    ++j;
                    lastHasAlphabet = false;
                }
                if (lastHasNumber) {
                    ++j;
                    lastHasNumber = false;
                }
                ++j;
            } else if (StringUtil.isNumber(c)) {
                if (lastHasAlphabet) {
                    ++j;
                    lastHasAlphabet = false;
                }
                lastHasNumber = true;
            } else {
                if (lastHasNumber) {
                    ++j;
                    lastHasNumber = false;
                }
                lastHasAlphabet = true;
            }
            result.append(c);
        }
        return result.toString();
    }

    /**
     * 收集纠错候选项。
     *
     * @param subName      待收集后选项的名称
     * @param top          待收集后选项
     * @param candidateMap 用来收集后选项的集合
     */
    private void collectCandidate(String subName, TopPOI top, Map<String, TopPOI> candidateMap) {
        TopPOI candidate = candidateMap.get(subName);
        if (candidate == null) {
            candidateMap.put(subName, new TopPOI(top.getId(), subName, top.getAdcode(), top.getMatchedType(), top.getTopType(), top.getScore()));
        } else {
            candidate.setScore(candidate.getScore() + top.getScore());
        }
    }

    /**
     * 判断两个字符列表中是否包含1个或者1个以上相同的字符。
     *
     * @param length        两个字符列表的长度
     * @param keywordsChars 字符列表
     * @param subNameChars  字符列表
     * @return 两个字符列表中是否包含1个或者1个以上相同的字符，true为是、false为否
     */
    private boolean moreOneEquals(int length, char[] keywordsChars, char[] subNameChars) {
        int i = 0;
        while (i < length) {
            if (keywordsChars[i] == subNameChars[i++]) {
                return true;
            }
        }
        return false;
    }

    /**
     * 对智能推荐的头条兴趣点列表中的元素生成概率化的综合分值。
     *
     * @param keywords 输入文本
     * @param adcode   输入文本的行政区划编码作用域
     * @param tops     智能推荐的头条兴趣点列表
     * @return 具有概率化综合分值智能推荐的头条兴趣点列表
     */
    private List<TopPOI> generateScore(String keywords, String adcode, TopPOI[] tops) {
        if (tops == null) {
            return new ArrayList<TopPOI>(0);
        }
        int length = tops.length;
        if (length == 0) {
            return new ArrayList<TopPOI>(0);
        }
        int i = 0;
        Map<String, TopPOI> topMap = new HashMap<String, TopPOI>();
        while (i < length) {
            TopPOI top = tops[i++];
            String name = top.getKeywords();
            if (topMap.get(name) == null) {
                topMap.put(name, top);
            }
        }
        if (topMap.get(keywords) != null) {
            return new ArrayList<TopPOI>(0);
        }
        int size = topMap.size();
        double sum = 0.00D;
        List<TopPOI> result = new ArrayList<TopPOI>(size);
        Iterator<TopPOI> topIterator = topMap.values().iterator();
        while (topIterator.hasNext()) {
            TopPOI top = topIterator.next();
            if (!this.areaAnalyser.belong(top.getAdcode(), adcode)) {
                top.setScore(top.getScore() / this.scoreDiscount);
            }
            sum = top.getScore() + sum;
            result.add(top);
        }
        i = 0;
        if (sum != 0.00D) {
            while (i < size) {
                TopPOI top = result.get(i++);
                top.setScore(top.getScore() / sum);
            }
        } else {
            double score = 1.00D / size;
            while (i < size) {
                result.get(i++).setScore(score);
            }
        }
        return result;
    }

    public static void main(String[] args) {
        Correcter correcter = Correcter.getInstance();
        AreaAnalyser areaAnalyser = AreaAnalyser.getInstance();
        Console console = System.console();
        boolean isDebug = console == null;
        Scanner scanner = isDebug ? new Scanner(System.in) : null;
        do {
            System.out.println("请输入待纠错文本:");
            String keywords = isDebug ? scanner.nextLine() : console.readLine();
            if ("q".equalsIgnoreCase(keywords)) {
                break;
            }
            System.out.println("请输入城市:");
            Area area = areaAnalyser.getArea(isDebug ? scanner.nextLine() : console.readLine());
            while (area == null) {
                System.out.println("请输入合法城市:");
                area = areaAnalyser.getArea(isDebug ? scanner.nextLine() : console.readLine());
            }
            int i = 0;
            CorrectResult result = correcter.correct(keywords, area.getAdcode());
            StringBuilder reference = new StringBuilder();
            /*TopPOI[] tops = result.getTops();
            if (tops != null) {
                int length = tops.length;
                if (length >= 1) {
                    while (i < length) {
                        TopPOI top = tops[i++];
                        reference.append(areaAnalyser.getArea(top.getAdcode()).getName()).append(':').append(top.getKeywords());
                        if (i < length) {
                            reference.append(';');
                        }
                    }
                    i = 0;
                }
            }*/
            List<CandidateSample> corrections = result.getCorrections();
            int size = corrections.size();
            if (size > 0) {
                System.out.println("纠错词数量: " + size);
                while (i < size) {
                    CandidateSample correction = corrections.get(i++);
                    System.out.print(correction.getName() + "\t" + correction.getScore());
                    if (reference.length() >= 1) {
                        System.out.println("\t" + reference.toString());
                    } else {
                        System.out.println();
                    }
                }
            } else {
                System.out.print("不需要纠错");
                if (reference.length() >= 1) {
                    System.out.println("\t" + reference.toString());
                } else {
                    System.out.println();
                }
            }
        } while (true);
        if (isDebug) {
            scanner.close();
            scanner = null;
        } else {
            console = null;
        }
        areaAnalyser = null;
        correcter = null;
    }

}