package com.lisf.search.correct.core;

import com.lisf.search.aer.core.AreaAnalyser;
import com.lisf.search.aer.pojo.Area;
import com.lisf.search.aer.pojo.AreaLevel;
import com.lisf.search.aer.util.AreaConfig;
import com.lisf.search.aer.util.AreaConstants;
import com.lisf.search.correct.comparator.RangeLengthComparator;
import com.lisf.search.correct.comparator.TopComparator;
import com.lisf.search.correct.pojo.NodeObject;
import com.lisf.search.correct.pojo.RangeObject;
import com.lisf.search.correct.util.CorrectConfig;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.pojo.MatchedType;
import com.lisf.search.pojo.TopPOI;
import com.lisf.search.pojo.TopPOIType;
import com.lisf.search.spell.core.Spell;
import com.lisf.search.util.common.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Console;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.*;

/**
 * 知识库模型智能推荐器。
 *
 * @author lisf
 */
public class EruditeRecommender {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(EruditeRecommender.class);

    /**
     * 知识库模型智能推荐器的实例
     */
    private static EruditeRecommender instance = null;

    /**
     * 获取知识库模型智能推荐器实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 配置信息
     */
    private CorrectConfig config = null;

    /**
     * 数据的字符集编码
     */
    private String charset = null;

    /**
     * 知识库模型的内存模式，true表示全内存模式、false表示非全内存模式
     */
    private boolean mode = false;

    /**
     * 知识库模型选取范围节点的数量限制
     */
    private int chooseRangeNodeNumLimit = 0;

    /**
     * 知识库模型召回范围节点的数量限制
     */
    private int recallRangeNodeNumLimit = 0;

    /**
     * 知识库模型选取头条兴趣点的数量
     */
    private int chooseTopSize = 0;

    /**
     * 知识库模型召回头条兴趣点的数量
     */
    private int recallTopSize = 0;

    /**
     * 知识库模型召回的头条兴趣点所属行政区划编码与规定的行政区划编码不匹配时综合分值的折扣
     */
    private double scoreDiscount = 0.00D;

    /**
     * 国家级行政区默认编码
     */
    private String defaultCountryAdcode = null;

    /**
     * 知识库模型输入选取头条兴趣点数量参数是否生效可用，true为生效可用、false为失效不可用
     */
    private boolean inSizeEnable = false;

    /**
     * 双数组Trie树的base数组
     */
    private int[] base = null;

    /**
     * 双数组Trie树的check数组
     */
    private int[] check = null;

    /**
     * 在知识库模型中的开始位置数组
     */
    private int[] from = null;

    /**
     * 在知识库模型中出现的次数数组
     */
    private int[] length = null;

    /**
     * 知识库模型中兴趣点ID数组
     */
    private String[] id = null;

    /**
     * 知识库模型中兴趣点ID位置数组
     */
    private long[] idPosition = null;

    /**
     * 知识库模型中兴趣点头条类型数组
     */
    private byte[] topType = null;

    /**
     * 知识库模型中兴趣点所属行政区划编码数组
     */
    private String[] adcode = null;

    /**
     * 知识库模型中关键词编码数组
     */
    private int[] element = null;

    /**
     * 拼音转换器
     */
    private SpellConvertor spellConvertor = null;

    /**
     * 特征分析器
     */
    private FeatureALU featureALU = null;

    /**
     * 匹配知识库模型召回长度的降序比较器
     */
    private RangeLengthComparator rangeLengthComparator = null;

    /**
     * 头条兴趣点综合分值的降序比较器
     */
    private TopComparator topComparator = null;

    /**
     * 行政区解析器
     */
    private AreaAnalyser areaAnalyser = null;

    /**
     * 头条兴趣点内容输入流，非全内存模式时有用
     */
    private FileInputStream reader = null;

    /**
     * 汉字转拼音工具
     */
    private Spell spell = null;

    /**
     * 构造方法
     */
    private EruditeRecommender() {
        this.config = CorrectConfig.getInstance();
        this.charset = this.config.getConfig("data.charset", CorrectConstants.DEFAULT_DATA_CHARSET);
        this.mode = Boolean.parseBoolean(this.config.getConfig("config.erudite.model.mode", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_MODE));
        this.chooseRangeNodeNumLimit = Integer.parseInt(this.config.getConfig("config.erudite.range.node.num.choose.limit", CorrectConstants.DEFAULT_CONFIG_ERUDITE_RANGE_NODE_NUM_CHOOSE_LIMIT));
        this.recallRangeNodeNumLimit = Integer.parseInt(this.config.getConfig("config.erudite.range.node.num.recall.limit", CorrectConstants.DEFAULT_CONFIG_ERUDITE_RANGE_NODE_NUM_RECALL_LIMIT));
        this.chooseTopSize = Integer.parseInt(this.config.getConfig("config.erudite.top.size.choose.limit", CorrectConstants.DEFAULT_CONFIG_ERUDITE_TOP_SIZE_CHOOSE_LIMIT));
        this.recallTopSize = Integer.parseInt(this.config.getConfig("config.erudite.top.size.recall.limit", CorrectConstants.DEFAULT_CONFIG_ERUDITE_TOP_SIZE_RECALL_LIMIT));
        this.scoreDiscount = Double.parseDouble(this.config.getConfig("config.erudite.unmatch.adcode.score.discount", CorrectConstants.DEFAULT_CONFIG_UNMATCH_ADCODE_SCORE_DISCOUNT));
        this.defaultCountryAdcode = AreaConfig.getInstance().getConfig().getProperty("config.default.country.adcode", AreaConstants.DEFAULT_COUNTRY_DEFAULT_ADCODE);
        this.inSizeEnable = Boolean.parseBoolean(this.config.getConfig("config.erudite.in.size.enable", CorrectConstants.DEFAULT_CONFIG_IN_SIZE_ENABLE));
        this.spellConvertor = SpellConvertor.getInstance();
        this.featureALU = FeatureALU.getInstance();
        this.rangeLengthComparator = new RangeLengthComparator();
        this.topComparator = new TopComparator();
        this.areaAnalyser = AreaAnalyser.getInstance();
        this.spell = new Spell();
        this.load(this.config.getConfig("config.erudite.model.path", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_PATH));
    }

    /**
     * 加载知识库模型。
     *
     * @param path 知识库模型路径
     */
    private void load(String path) {
        StringBuilder indexPath = new StringBuilder(path);
        int baseLength = indexPath.length();
        try {
            FileInputStream in = new FileInputStream(indexPath.append(this.config.getConfig("config.erudite.model.element.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_ELEMENT_NAME)).toString());
            indexPath.delete(baseLength, indexPath.length());
            byte[] bytes = new byte[4];
            in.read(bytes);
            ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
            int size = byteBuffer.getInt();
            byteBuffer.clear();
            bytes = new byte[size * 4];
            in.read(bytes);
            in.close();
            byteBuffer = ByteBuffer.wrap(bytes);
            int i = 0;
            this.element = new int[size];
            while (i < size) {
                this.element[i++] = byteBuffer.getInt();
            }
            byteBuffer.clear();

            in = new FileInputStream(indexPath.append(this.config.getConfig("config.erudite.model.code.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_CODE_NAME)).toString());
            indexPath.delete(baseLength, indexPath.length());
            bytes = new byte[4];
            in.read(bytes);
            byteBuffer = ByteBuffer.wrap(bytes);
            size = byteBuffer.getInt();
            byteBuffer.clear();
            bytes = new byte[size * 8];
            in.read(bytes);
            in.close();
            byteBuffer = ByteBuffer.wrap(bytes);
            i = 0;
            this.base = new int[size];
            this.check = new int[size];
            while (i < size) {
                this.base[i] = byteBuffer.getInt();
                this.check[i++] = byteBuffer.getInt();
            }
            byteBuffer.clear();

            in = new FileInputStream(indexPath.append(this.config.getConfig("config.erudite.model.range.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_RANGE_NAME)).toString());
            indexPath.delete(baseLength, indexPath.length());
            bytes = new byte[4];
            in.read(bytes);
            byteBuffer = ByteBuffer.wrap(bytes);
            size = byteBuffer.getInt();
            byteBuffer.clear();
            bytes = new byte[size * 8];
            in.read(bytes);
            in.close();
            byteBuffer = ByteBuffer.wrap(bytes);
            i = 0;
            this.from = new int[size];
            this.length = new int[size];
            while (i < size) {
                this.from[i] = byteBuffer.getInt();
                this.length[i++] = byteBuffer.getInt();
            }
            byteBuffer.clear();
            byteBuffer = null;

            indexPath.append(this.config.getConfig("config.erudite.model.content.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_CONTENT_NAME));
            in = new FileInputStream(indexPath.toString());
            bytes = new byte[4];
            in.read(bytes);
            byteBuffer = ByteBuffer.wrap(bytes);
            size = byteBuffer.getInt();
            byteBuffer.clear();
            i = 0;
            this.topType = new byte[size];
            if (this.mode) {
                this.id = new String[size];
                this.adcode = new String[size];
                while (i < size) {
                    bytes = new byte[2];
                    in.read(bytes);
                    byteBuffer = ByteBuffer.wrap(bytes);
                    bytes = new byte[byteBuffer.getShort()];
                    in.read(bytes);
                    this.id[i] = new String(bytes, this.charset);
                    bytes = new byte[1];
                    in.read(bytes);
                    byteBuffer = ByteBuffer.wrap(bytes);
                    this.topType[i] = byteBuffer.get();
                    bytes = new byte[1];
                    in.read(bytes);
                    byteBuffer = ByteBuffer.wrap(bytes);
                    bytes = new byte[byteBuffer.get()];
                    in.read(bytes);
                    this.adcode[i++] = new String(bytes, this.charset);
                }
                in.close();
            } else {
                this.idPosition = new long[size];
                bytes = new byte[size * 9];
                in.read(bytes);
                byteBuffer = ByteBuffer.wrap(bytes);
                while (i < size) {
                    this.idPosition[i] = byteBuffer.getLong();
                    this.topType[i++] = byteBuffer.get();
                }
                this.reader = in;
            }
            byteBuffer.clear();
            byteBuffer = null;
            indexPath.delete(0, indexPath.length());
            indexPath = null;
            in = null;
        } catch (IOException e) {
            EruditeRecommender.LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 获取知识库模型智能推荐器实例。
     *
     * @return 知识库模型智能推荐器实例
     */
    public static EruditeRecommender getInstance() {
        if (EruditeRecommender.instance == null) {
            synchronized (EruditeRecommender.lock) {
                if (EruditeRecommender.instance == null) {
                    EruditeRecommender.instance = new EruditeRecommender();
                }
            }
        }
        return EruditeRecommender.instance;
    }

    /**
     * 智能推荐与输入文本相关的头条兴趣点列表。
     *
     * @param text        输入文本
     * @param adcode      输入文本的行政区划编码作用域
     * @param size        推荐列表的最大大小
     * @param limitAdcode 是否严格限制在给定行政区划编码作用域范围内推荐，true为严格限制、false为不严格限制
     * @return 推荐的头条兴趣点列表
     */
    public TopPOI[] recommend(String text, String adcode, int size, boolean limitAdcode) {
        return this.recommend(text, adcode, size, limitAdcode, this.inSizeEnable);
    }

    /**
     * 智能推荐与输入文本相关的头条兴趣点列表。
     *
     * @param text         输入文本
     * @param adcode       输入文本的行政区划编码作用域
     * @param size         推荐列表的最大大小
     * @param limitAdcode  是否严格限制在给定行政区划编码作用域范围内推荐，true为严格限制、false为不严格限制
     * @param inSizeEnable 输入的推荐列表的最大大小size是否生效可用，true为生效可用、false为失效不可用
     * @return 推荐的头条兴趣点列表
     */
    public TopPOI[] recommend(String text, String adcode, int size, boolean limitAdcode, boolean inSizeEnable) {
        if (StringUtil.isEmpty(text)) {
            return new TopPOI[0];
        }
        text = CorrectConstants.MULTI_SPACE_REGEX.matcher(StringUtil.toSingleByteCharacter(StringUtil.toSimplifiedChinese(text).toLowerCase()).trim()).replaceAll(" ");
        if (!limitAdcode && text.length() == 1) {
            limitAdcode = true;
        }
        adcode = this.areaAnalyser.adjustArea(this.areaAnalyser.getArea(adcode), AreaLevel.CITY.getCode()).getAdcode();
        TopPOI[] tops = this.recommend(this.search(text), adcode, size, limitAdcode, inSizeEnable);
        if (tops == null || tops.length == 0) {
            tops = this.recommend4Spell(text, adcode, size, limitAdcode, inSizeEnable, tops);
            if (tops != null && tops.length > 0) {
                return tops;
            }
            if (text.indexOf(" ") >= 1) {
                text = text.replace(" ", "");
                tops = this.recommend(this.search(text), adcode, size, limitAdcode, inSizeEnable);
                if (tops == null || tops.length == 0) {
                    tops = this.recommend4Spell(text, adcode, size, limitAdcode, inSizeEnable, tops);
                }
            }
        }
        return tops;
    }

    /**
     * 智能推荐与输入文本拼音相关的头条兴趣点列表。
     *
     * @param text         输入文本
     * @param adcode       输入文本拼音的行政区划编码作用域
     * @param size         推荐列表的最大大小
     * @param limitAdcode  是否严格限制在给定行政区划编码作用域范围内推荐，true为严格限制、false为不严格限制
     * @param inSizeEnable 输入的推荐列表的最大大小size是否生效可用，true为生效可用、false为失效不可用
     * @param tops         与输入文本相关的头条兴趣点列表
     * @return 推荐的头条兴趣点列表
     */
    private TopPOI[] recommend4Spell(String text, String adcode, int size, boolean limitAdcode, boolean inSizeEnable, TopPOI[] tops) {
        text = this.spell.getSpellWithoutBlank(text, null);
        if (text == null) {
            return tops;
        }
        text = text.trim();
        if (StringUtil.isEmpty(text)) {
            return tops;
        }
        return this.recommend(this.search(text), adcode, size, limitAdcode, inSizeEnable);
    }

    /**
     * 知识库模型智能搜索输入的文本。
     *
     * @param text 输入的文本
     * @return 与输入文本相关的召回范围链表
     */
    private RangeObject search(String text) {
        RangeObject rootRange = new RangeObject(0, 0);
        RangeObject currentRange = rootRange;
        NodeObject first = new NodeObject(0, 0);
        NodeObject last = first;
        int charLength = text.length();
        while (first != null) {
            int offset = first.getOffset();
            int c = text.charAt(offset);
            int parentIndex = first.getIndex();
            if (parentIndex >= 0) {
                int childIndex = this.base[parentIndex] + c;
                // 对所有字符都做解析
                if (childIndex >= 0 && this.check[childIndex] == parentIndex) {
                    if (offset == charLength - 1) {
                        if (this.length[childIndex] >= 1) {
                            RangeObject nextRange = new RangeObject(this.from[childIndex], this.length[childIndex]);
                            if (c > 127) {
                                nextRange.setType(MatchedType.CHINESE_CHARACTER);
                            } else {
                                nextRange.setType(MatchedType.ENGLISH_CHARACTER);
                            }
                            currentRange.setNext(nextRange);
                            currentRange = nextRange;
                        }
                    } else {
                        NodeObject next = new NodeObject(offset + 1, childIndex);
                        last.setNext(next);
                        last = next;
                    }
                }
                if ('a' <= c && c <= 'z') {
                    // 对输入的拼音字符做解析
                    int pinyinIndex = c - 97;// 'a'==97,因为拼音数组中以字母都以0计数，即a=0,b=1....，所以这儿转换成从0开始计数
                    char[] currChineseCharacter = this.spellConvertor.getChineses(pinyinIndex);
                    int chineseCharacterLength = currChineseCharacter.length;
                    char[][] currPinyin = this.spellConvertor.getSpells(pinyinIndex);
                    for (int index = 0; index < chineseCharacterLength; index++) {
                        // 对每个拼音转换过来的字符做解析
                        int code = currChineseCharacter[index];
                        childIndex = this.base[parentIndex] + code;
                        if (childIndex < 0 || this.check[childIndex] != parentIndex) {
                            continue;
                        }
                        // 对存在子节点的字符做拼音匹配，确定偏移量。
                        char[] currPinyinCharacter = currPinyin[index];
                        int currPinyinLength = currPinyinCharacter.length;
                        for (int i = offset, j = 0; i < charLength && j < currPinyinLength; i++, j++) {
                            if (text.charAt(i) != currPinyinCharacter[j] || text.charAt(i) == '\t') {
                                break;
                            }
                            if (i == charLength - 1) {
                                if (this.length[childIndex] >= 1) {
                                    RangeObject nextRange = new RangeObject(this.from[childIndex], this.length[childIndex]);
                                    nextRange.setType(MatchedType.SPELL_CHARACTER);
                                    currentRange.setNext(nextRange);
                                    currentRange = nextRange;
                                }
                            } else if (currPinyinCharacter[j + 1] == '\t') {
                                int nextOffset = i + 1;
                                if (text.charAt(nextOffset) == '\'' || text.charAt(nextOffset) == ' ') {
                                    if (nextOffset == charLength - 1) {
                                        if (this.length[childIndex] >= 1) {
                                            RangeObject nextRange = new RangeObject(this.from[childIndex], this.length[childIndex]);
                                            nextRange.setType(MatchedType.SPELL_CHARACTER);
                                            currentRange.setNext(nextRange);
                                            currentRange = nextRange;
                                        }
                                        continue;
                                    } else {
                                        last.setNext(new NodeObject(i + 2, childIndex));
                                    }
                                } else {
                                    last.setNext(new NodeObject(nextOffset, childIndex));
                                }
                                last = last.getNext();
                                ++j;
                            }
                        }
                    }
                }
            }
            first = first.getNext();
        }
        return this.deduplicate(rootRange);
    }

    /**
     * 去除范围信息中的重复节点。（针对拼音搜索时...汉字搜索不存在范围重复问题）
     *
     * @param range 召回范围信息根节点
     * @return 去除重复后的召回范围信息根节点
     */
    private RangeObject deduplicate(RangeObject range) {
        RangeObject current = range.getNext();
        while (current != null) {
            int currFrom = current.getFrom();
            RangeObject next = current.getNext(), previous = current;
            while (next != null) {
                int nextFrom = next.getFrom();
                if (currFrom == nextFrom) {
                    int nextLength = next.getLength();
                    if (current.getLength() < nextLength) {
                        current.setLength(nextLength);
                    }
                    previous.setNext(next.getNext());
                } else if (currFrom > nextFrom) {
                    int nextLength = next.getLength();
                    int nextTo = nextFrom + nextLength;
                    if (currFrom >= nextTo) {
                        previous = previous.getNext();
                    } else {
                        current.setFrom(nextFrom);
                        int currTo = currFrom + current.getLength();
                        if (currTo < nextTo) {
                            current.setLength(nextLength);
                        } else {
                            current.setLength(currTo - nextFrom);
                        }
                        previous.setNext(next.getNext());
                    }
                } else {
                    int currTo = currFrom + current.getLength();
                    if (currTo <= nextFrom) {
                        previous = previous.getNext();
                    } else {
                        int nextTo = nextFrom + next.getLength();
                        if (nextTo > currTo) {
                            current.setLength(nextTo - currFrom);
                        }
                        previous.setNext(next.getNext());
                    }
                }
                next = next.getNext();
            }
            current = current.getNext();
        }
        return range;
    }

    /**
     * 智能推荐与召回范围链表相关的头条兴趣点列表。
     *
     * @param range        召回范围链表
     * @param adcode       召回范围链表的行政区划编码作用域
     * @param size         推荐列表的最大大小
     * @param limitAdcode  是否严格限制在给定行政区划编码作用域范围内推荐，true为严格限制、false为不严格限制
     * @param inSizeEnable 输入的推荐列表的最大大小size是否生效可用，true为生效可用、false为失效不可用
     * @return 推荐的头条兴趣点列表
     */
    private TopPOI[] recommend(RangeObject range, String adcode, int size, boolean limitAdcode, boolean inSizeEnable) {
        int j = 0;
        int count = 0;
        List<RangeObject> rangeList = this.recallAndSort(range);
        int rangeSize = rangeList.size();
        if (this.chooseRangeNodeNumLimit < rangeSize) {
            rangeSize = this.chooseRangeNodeNumLimit;
        }
        Map<String, TopPOI> topMap = new LinkedHashMap<String, TopPOI>();
        while (j < rangeSize) {
            range = rangeList.get(j++);
            int i = 0;
            MatchedType matchedType = range.getType();
            int index = range.getFrom();
            int to = index + range.getLength();
            while (i++ < this.recallTopSize && index < to) {
                String id = this.getId(index);
                if (!StringUtil.isEmpty(id)) {
                    TopPOIType topType = this.getTopType(index);
                    TopPOI existedTop = topMap.get(id);
                    if (existedTop == null) {
                        if (TopPOIType.POI == topType && !StringUtil.isEmpty(adcode) && !adcode.equals(this.defaultCountryAdcode)) {
                            String currAdcode = this.getAdcode(index);
                            if (!StringUtil.isEmpty(currAdcode)) {
                                if (limitAdcode) {
                                    if (this.areaAnalyser.belong(currAdcode, adcode)) {
                                        topMap.put(id, new TopPOI(id, this.getKeywords(index), currAdcode, matchedType, topType, this.featureALU.getScore(id)));
                                        ++count;
                                    }
                                } else {
                                    double score = this.featureALU.getScore(id);
                                    topMap.put(id, new TopPOI(id, this.getKeywords(index), currAdcode, matchedType, topType, this.areaAnalyser.belong(currAdcode, adcode) ? score : this.scoreDiscount * score));
                                    ++count;
                                }
                            }
                        } else {
                            topMap.put(id, new TopPOI(id, this.getKeywords(index), this.defaultCountryAdcode, matchedType, topType, this.featureALU.getScore(id)));
                            ++count;
                        }
                    } else if (TopPOIType.POI == topType) {
                        if (TopPOIType.POI != existedTop.getTopType()) {
                            existedTop.setKeywords(this.getKeywords(index));
                            existedTop.setTopType(TopPOIType.POI);
                        }
                    } else if (TopPOIType.BRAND == topType) {
                        if (TopPOIType.CATEGORY == existedTop.getTopType()) {
                            existedTop.setKeywords(this.getKeywords(index));
                            existedTop.setTopType(TopPOIType.BRAND);
                        }
                    }
                }
                ++index;
            }
        }
        TopPOI[] tops = topMap.values().toArray(new TopPOI[count]);
        topMap.clear();
        topMap = null;
        if (count >= 1 && tops[0].getTopType() != TopPOIType.POI) {
            return new TopPOI[]{tops[0]};
        }
        if (!inSizeEnable || size > this.chooseTopSize) {
            size = this.chooseTopSize;
        }
        if (size >= count) {
            tops = this.filter(count, tops, TopPOIType.POI);
            Arrays.sort(tops, this.topComparator);
            return tops;
        } else {
            return this.sortAndFilter(tops, count - 1, size, TopPOIType.POI);
        }
    }

    /**
     * 按照给定的头条兴趣点类型过滤头条兴趣点列表。
     *
     * @param size    待过滤的头条兴趣点列表大小
     * @param tops    待过滤的头条兴趣点列表
     * @param topType 给定的头条兴趣点类型
     * @return 过滤后的头条兴趣点列表
     */
    private TopPOI[] filter(int size, TopPOI[] tops, TopPOIType topType) {
        int i = 0;
        List<TopPOI> topList = new ArrayList<TopPOI>();
        while (i < size) {
            TopPOI top = tops[i++];
            if (top.getTopType() == topType) {
                topList.add(top);
            }
        }
        tops = null;
        return topList.toArray(new TopPOI[topList.size()]);
    }

    /**
     * 将头条兴趣点列表调整为大根堆。
     *
     * @param tops 头条兴趣点列表
     * @param i    堆调整的开始位置
     * @param end  堆调整的结束位置
     */
    private void sift(TopPOI[] tops, int i, int end) {
        int j = (2 * i) + 1;
        while (j <= end) {
            if (j < end && tops[j].getScore() < tops[j + 1].getScore()) {
                ++j;
            }
            if (tops[i].getScore() >= tops[j].getScore()) {
                return;
            } else {
                TopPOI top = tops[i];
                tops[i] = tops[j];
                tops[j] = top;
                i = j;
                j = (2 * i) + 1;
            }
        }
    }

    /**
     * 对输入的头条兴趣点列表综合分值降序排序并按照给定的头条兴趣点列表大小、类型过滤头条兴趣点列表。
     *
     * @param tops    输入的头条兴趣点列表
     * @param end     输入的头条兴趣点列表结束位置
     * @param topSize 给定的头条兴趣点列表大小
     * @param topType 给定的头条兴趣点类型
     * @return 排序并过滤后的头条兴趣点列表
     */
    private TopPOI[] sortAndFilter(TopPOI[] tops, int end, int topSize, TopPOIType topType) {
        int i = (end - 1) / 2;
        while (i >= 0) {
            this.sift(tops, i--, end);
        }
        i = end;
        end = end - topSize + 1;
        if (end < 1) {
            end = 1;
        }
        TopPOI top = tops[0];
        tops[0] = tops[i];
        tops[i--] = top;
        List<TopPOI> result = new ArrayList<TopPOI>();
        if (top.getTopType() == topType) {
            result.add(top);
        } else if (--end < 1) {
            end = 1;
        }
        while (i >= end) {
            this.sift(tops, 0, i);
            top = tops[0];
            tops[0] = tops[i];
            tops[i--] = top;
            if (top.getTopType() == topType) {
                result.add(top);
            } else if (--end < 1) {
                end = 1;
            }
        }
        if (end == 1 && i < end && tops[0].getTopType() == topType) {
            result.add(tops[0]);
        }
        tops = null;
        return result.toArray(new TopPOI[result.size()]);
    }

    /**
     * 根据召回范围节点的数量限制从召回范围链表获取召回范围列表后再按召回节点的召回长度降序排序。
     *
     * @param range 召回范围链表
     * @return 按召回长度降序排序后的召回节点列表
     */
    private List<RangeObject> recallAndSort(RangeObject range) {
        List<RangeObject> rangeList = new ArrayList<RangeObject>();
        range = range.getNext();
        int i = 0;
        while (i++ < this.recallRangeNodeNumLimit && range != null) {
            rangeList.add(range);
            range = range.getNext();
        }
        int size = rangeList.size();
        if (size >= 1) {
            i = 0;
            while (i < size) {
                rangeList.get(i++).setNext(null);
            }
            Collections.sort(rangeList, this.rangeLengthComparator);
        }
        return rangeList;
    }

    /**
     * 根据索引位置获取兴趣点ID。
     *
     * @param index 索引位置
     * @return 兴趣点ID
     */
    public String getId(int index) {
        if (this.mode) {
            return this.id[index];
        } else {
            String id = null;
            try {
                this.reader.getChannel().position(this.idPosition[index]);
                byte[] bytes = new byte[2];
                this.reader.read(bytes);
                bytes = new byte[ByteBuffer.wrap(bytes).getShort()];
                this.reader.read(bytes);
                id = new String(bytes, this.charset);
            } catch (IOException e) {
                EruditeRecommender.LOGGER.error(e.getMessage(), e);
            }
            return id;
        }
    }

    /**
     * 根据索引位置获取兴趣点所属行政区划的编码。
     *
     * @param index 索引位置
     * @return 兴趣点所属行政区划的编码
     */
    private String getAdcode(int index) {
        if (this.mode) {
            return this.adcode[index];
        } else {
            String adcode = null;
            try {
                long position = this.idPosition[index];
                this.reader.getChannel().position(position);
                byte[] bytes = new byte[2];
                this.reader.read(bytes);
                this.reader.getChannel().position(ByteBuffer.wrap(bytes).getShort() + position + 2);
                bytes = new byte[1];
                this.reader.read(bytes);
                bytes = new byte[ByteBuffer.wrap(bytes).get()];
                this.reader.read(bytes);
                adcode = new String(bytes, this.charset);
            } catch (IOException e) {
                EruditeRecommender.LOGGER.error(e.getMessage(), e);
            }
            return adcode;
        }
    }

    /**
     * 根据索引位置获取与兴趣点相关的关键词。
     *
     * @param index 索引位置
     * @return 与兴趣点相关的关键词
     */
    private String getKeywords(int index) {
        int checkIndex = this.element[index];
        int baseIndex = this.check[checkIndex];
        StringBuffer text = new StringBuffer();
        text.append((char) (checkIndex - this.base[baseIndex]));
        while (true) {
            checkIndex = baseIndex;
            baseIndex = this.check[checkIndex];
            if (baseIndex <= 0) {
                break;
            }
            text.insert(0, (char) (checkIndex - this.base[baseIndex]));
        }
        text.insert(0, (char) checkIndex);
        return text.toString();
    }

    /**
     * 根据索引位置获取兴趣点头条类型。
     *
     * @param index 索引位置
     * @return 兴趣点头条类型
     */
    private TopPOIType getTopType(int index) {
        byte topType = this.topType[index];
        if (TopPOIType.CATEGORY.getCode() == topType) {
            return TopPOIType.CATEGORY;
        } else if (TopPOIType.BRAND.getCode() == topType) {
            return TopPOIType.BRAND;
        } else {
            return TopPOIType.POI;
        }
    }

    public static void main(String[] args) {
        EruditeRecommender eruditeRecommender = EruditeRecommender.getInstance();
        AreaAnalyser areaAnalyser = AreaAnalyser.getInstance();
        Console console = System.console();
        do {
            int i = 0;
            System.out.println("请输入待推荐文本:");
            String text = console.readLine();
            if ("q".equalsIgnoreCase(text)) {
                break;
            }
            System.out.println("请输入城市:");
            Area area = areaAnalyser.getArea(console.readLine());
            while (area == null) {
                System.out.println("请输入合法城市:");
                area = areaAnalyser.getArea(console.readLine());
            }
            TopPOI[] tops = eruditeRecommender.recommend(text, area.getAdcode(), 10, false);
            int length = tops.length;
            System.out.println(length);
            while (i < length) {
                TopPOI top = tops[i++];
                System.out.println(top.getId() + "\t" + top.getKeywords() + "\t" + top.getAdcode() + "\t" + top.getScore());
            }
        } while (true);
    }

}