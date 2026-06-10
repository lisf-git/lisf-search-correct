package com.lisf.search.correct.model;

import com.lisf.search.aer.core.AreaAnalyser;
import com.lisf.search.aer.pojo.Area;
import com.lisf.search.aer.util.AreaConfig;
import com.lisf.search.aer.util.AreaConstants;
import com.lisf.search.correct.comparator.ChildrenNumComparator;
import com.lisf.search.correct.comparator.KeywordsContentComparator;
import com.lisf.search.correct.comparator.TrieNodeComparator;
import com.lisf.search.correct.core.FeatureALU;
import com.lisf.search.correct.pojo.*;
import com.lisf.search.correct.util.CorrectConfig;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.pojo.Fields;
import com.lisf.search.pojo.TopPOIType;
import com.lisf.search.qsp.QSP;
import com.lisf.search.qsp.QSPResult;
import com.lisf.search.qsp.tag.TagAnalyzer;
import com.lisf.search.qsp.type.TypeAnalyzer;
import com.lisf.search.util.common.FileUtil;
import com.lisf.search.util.common.StringUtil;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.*;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.TermQuery;
import org.apache.lucene.store.FSDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.Map.Entry;
import java.util.regex.Matcher;

/**
 * 知识库模型生成器模板。
 *
 * @author lisf
 *
 */
public abstract class AbstractEruditeModelGenerator {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractEruditeModelGenerator.class);

    /**
     * 配置信息
     */
    protected CorrectConfig config = null;

    /**
     * 字符集编码
     */
    protected String charset = null;

    /**
     * 知识库模型选取同义词数量大小的最大限度
     */
    private int chooseSynonymSizeLimit = 0;

    /**
     * 知识库模型生成同义词数量大小的最大限度
     */
    private int generateSynonymSizeLimit = 0;

    /**
     * 知识库模型重点关注关键词数据是否需要排序，true为需要、false为不需要
     */
    private boolean attentionsNeedSort = false;

    /**
     * 知识库模型是否开启调试模式，true为开启、false关闭
     */
    private boolean debugEnable = false;

    /**
     * 国家级行政区默认编码
     */
    protected String defaultCountryAdcode = null;

    /**
     * 双数组Trie树的base数组
     */
    private int[] base = null;

    /**
     * 双数组Trie树的check数组
     */
    private int[] check = null;

    /**
     * 最小可用编码
     */
    private int minFreeCode = 0;

    /**
     * 在知识库模型中的开始位置数组
     */
    private int[] from = null;

    /**
     * 在知识库模型中出现的次数数组
     */
    private int[] length = null;

    /**
     * 头条兴趣点数据的内容对象数组
     */
    private TopPOIContentObject[] content = null;

    /**
     * 知识库模型所包含元素编码数组
     */
    private int[] element = null;

    /**
     * 在知识库模型中出现过的汉字字符集频率
     */
    private Map<Character, Integer> characterFrequencyMap = null;

    /**
     * 知识库模型数据来源索引文件
     */
    private File indexPath = null;

    /**
     * 多值字段集合
     */
    private Set<String> multiValueIncludes = null;

    /**
     * 包含字段集合
     */
    protected Set<String> fetchIncludes = null;

    /**
     * 排除字段集合
     */
    private Set<String> fetchExcludes = null;

    /**
     * 行政区解析器
     */
    protected AreaAnalyser areaAnalyser = null;

    /**
     * 索引中类型是int的字段名称集合
     */
    private Set<String> intValueFieldSet = null;

    /**
     * 索引中类型是long的字段名称集合
     */
    private Set<String> longValueFieldSet = null;

    /**
     * 索引中类型是数值的字段名称集合
     */
    private Set<String> numberValueFieldSet = null;

    /**
     * TrieNode对象升序的比较器
     */
    private TrieNodeComparator trieNodeComparator = null;

    /**
     * 子节点数量的降序比较器
     */
    private ChildrenNumComparator childrenNumComparator = null;

    /**
     * 知识库模型中关键词的升序比较器
     */
    private KeywordsContentComparator keywordsContentComparator = null;

    /**
     * 特征分析器
     */
    protected FeatureALU featureALU = null;

    protected AbstractEruditeModelGenerator() {
        this.config = CorrectConfig.getInstance();
        this.charset = this.config.getConfig("data.charset", CorrectConstants.DEFAULT_DATA_CHARSET);
        this.chooseSynonymSizeLimit = Integer.parseInt(this.config.getConfig("config.erudite.synonym.size.choose.limit", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SYNONYM_SIZE_CHOOSE_LIMIT));
        this.generateSynonymSizeLimit = Integer.parseInt(this.config.getConfig("config.erudite.synonym.size.generate.limit", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SYNONYM_SIZE_GENERATE_LIMIT));
        this.attentionsNeedSort = Boolean.parseBoolean(this.config.getConfig("config.erudite.attentions.need.sort", CorrectConstants.DEFAULT_CONFIG_ERUDITE_ATTENTIONS_NEED_SORT));
        this.debugEnable = Boolean.parseBoolean(this.config.getConfig("config.erudite.debug.enable", CorrectConstants.DEFAULT_CONFIG_ERUDITE_DEBUG_ENABLE));
        this.defaultCountryAdcode = AreaConfig.getInstance().getConfig().getProperty("config.default.country.adcode", AreaConstants.DEFAULT_COUNTRY_DEFAULT_ADCODE);
        this.indexPath = new File(this.config.getConfig("config.erudite.src.index.path", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SRC_INDEX_PATH));
        this.multiValueIncludes = this.generateSetConfig(this.config.getConfig("config.erudite.src.multi.value.includes", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SRC_MULTI_VALUE_INCLUDES));
        this.fetchIncludes = this.generateSetConfig(this.config.getConfig("config.erudite.src.fetch.includes", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SRC_FETCH_INCLUDES));
        this.fetchExcludes = this.generateSetConfig(this.config.getConfig("config.erudite.src.fetch.excludes", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SRC_FETCH_EXCLUDES));
        this.areaAnalyser = AreaAnalyser.getInstance();

        this.intValueFieldSet = new HashSet<String>();
        this.intValueFieldSet.add(Fields.PRIORITY.getName());
        this.intValueFieldSet.add("en_flag");
        this.longValueFieldSet = new HashSet<String>();
        this.longValueFieldSet.add(Fields.POPULARITY.getName());
        this.numberValueFieldSet = new HashSet<String>();
        this.numberValueFieldSet.addAll(this.intValueFieldSet);
        this.numberValueFieldSet.addAll(this.longValueFieldSet);
        this.numberValueFieldSet.add(Fields.LON.getName());
        this.numberValueFieldSet.add(Fields.LAT.getName());
        this.trieNodeComparator = new TrieNodeComparator();
        this.childrenNumComparator = new ChildrenNumComparator();
        this.keywordsContentComparator = new KeywordsContentComparator();
        this.featureALU = FeatureALU.getInstance();
        this.characterFrequencyMap = new HashMap<Character, Integer>();
        this.loadAttentions(this.config.getConfig("config.erudite.attentions.path", CorrectConstants.DEFAULT_CONFIG_ERUDITE_ATTENTIONS_PATH), this.charset);
    }

    /**
     * 生成集合配置
     *
     * @param configValue 配置值
     * @return 集合配置
     */
    private Set<String> generateSetConfig(String configValue) {
        String[] infos = CorrectConstants.COMMA_REGEX.split(configValue, 0);
        int i = 0;
        int size = infos.length;
        Set<String> setConfig = new HashSet<String>((int) Math.ceil(size / 0.75D));
        while (i < size) {
            setConfig.add(infos[i++]);
        }
        return setConfig;
    }

    /**
     * 生成Lucene的索引搜索器。
     *
     * @param adcode 行政区划的编码
     * @return Lucene的索引搜索器
     * @throws IOException
     */
    protected IndexSearcher generateIndexSearcher(String adcode) throws IOException {
        IndexReader reader = null;
        if (StringUtil.isEmpty(adcode)) {
            reader = this.generateIndexReader(this.indexPath);
        } else {
            adcode = adcode.trim();
            if (adcode.length() == 0) {
                reader = this.generateIndexReader(this.indexPath);
            } else {
                if (this.areaAnalyser.isMunicipalityOrSpecial(adcode)) {
                    reader = this.generateIndexReader(new File(this.indexPath, adcode));
                } else {
                    reader = DirectoryReader.open(FSDirectory.open(new File(new File(this.indexPath, this.areaAnalyser.getAreaParents(adcode).get(0).getAdcode()), adcode).toPath()));
                }
            }
        }
        return new IndexSearcher(reader);
    }

    /**
     * 递归查找给定目录下的所有Lucene索引，并将它们的DirectoryReader对象添加到indexReaders列表中
     *
     * @param dir          当前目录
     * @param indexReaders 存放所有查找到的DirectoryReader对象的列表
     * @throws IOException
     */
    private void find(File dir, List<DirectoryReader> indexReaders) throws IOException {
        if (!dir.isDirectory()) {
            AbstractEruditeModelGenerator.LOGGER.debug(new StringBuilder(dir.getAbsolutePath()).append(" is file, ignore").toString());
            return;
        } else {
            FSDirectory directory = FSDirectory.open(dir.toPath());
            if (DirectoryReader.indexExists(directory)) {
                indexReaders.add(DirectoryReader.open(directory));
            } else {
                File[] files = dir.listFiles();
                if (files != null) {
                    int i = 0;
                    int length = files.length;
                    while (i < length) {
                        this.find(files[i++], indexReaders);
                    }
                    files = null;
                }
            }
        }
    }

    /**
     * 生成Lucene索引读取器，如果给定目录下有多个索引，则将它们的DirectoryReader对象合并成一个MultiReader对象返回
     *
     * @param indexDir 索引目录
     * @return Lucene索引读取器
     * @throws IOException
     */
    private IndexReader generateIndexReader(File indexDir) throws IOException {
        List<DirectoryReader> indexReaders = new ArrayList<DirectoryReader>();
        this.find(indexDir, indexReaders);
        int size = indexReaders.size();
        if (size == 1) {
            return indexReaders.get(0);
        }
        return new MultiReader(indexReaders.toArray(new DirectoryReader[size]), false);
    }

    /**
     * 根据指定的搜索字段和搜索条件值生成搜索Query
     *
     * @param searchField 指定的搜索字段
     * @param condition   指定的搜索条件值，多个条件值之间用逗号分隔
     * @return 生成的搜索Query
     */
    protected BooleanQuery generateQuery(String searchField, String condition) {
        int i = 0;
        BooleanQuery.Builder query = new BooleanQuery.Builder();
        String[] conditions = CorrectConstants.COMMA_REGEX.split(condition, 0);
        int size = conditions.length;
        while (i < size) {
            query.add(new TermQuery(new Term(searchField, conditions[i++])), BooleanClause.Occur.SHOULD);
        }
        return query.build();
    }

    /**
     * Lucene中的doc转Java中的Map
     *
     * @param doc Lucene中的doc
     * @return Java中的Map
     */
    @SuppressWarnings("unchecked")
    protected Map<String, Object> doc2Map(Document doc) {
        Map<String, Object> map = new HashMap<String, Object>();
        Iterator<IndexableField> fieldIterator = doc.iterator();
        while (fieldIterator.hasNext()) {
            IndexableField field = fieldIterator.next();
            String rawFieldName = field.name();
            String[] fieldName = CorrectConstants.DOT_REGEX.split(rawFieldName, 0);
            if (this.fetchExcludes.contains(rawFieldName) || this.fetchExcludes.contains(fieldName[0])) {
                continue;
            }
            Map<String, Object> fieldMap = map;
            int size = fieldName.length - 1;
            int i = 0;
            while (i < size) {
                Map<String, Object> currMap = (Map<String, Object>) fieldMap.get(fieldName[i]);
                if (currMap == null) {
                    currMap = new HashMap<String, Object>();
                    fieldMap.put(fieldName[i], currMap);
                }
                fieldMap = currMap;
                ++i;
            }
            if (this.multiValueIncludes.contains(rawFieldName)) {
                List<String> values = (List<String>) fieldMap.get(fieldName[i]);
                if (values == null) {
                    values = new ArrayList<String>();
                    fieldMap.put(fieldName[i], values);
                }
                String value = field.stringValue();
                if (!StringUtil.isEmpty(value)) {
                    value = value.trim();
                    if (value.length() != 0) {
                        values.add(value);
                    }
                }
            } else if (this.numberValueFieldSet.contains(fieldName[i])) {
                Number value = field.numericValue();
                if (value != null) {
                    if (this.intValueFieldSet.contains(fieldName[i])) {
                        fieldMap.put(fieldName[i], Integer.valueOf(value.intValue()));
                    } else if (this.longValueFieldSet.contains(fieldName[i])) {
                        fieldMap.put(fieldName[i], Long.valueOf(value.longValue()));
                    } else {
                        fieldMap.put(fieldName[i], Double.valueOf(value.doubleValue()));
                    }
                }
            } else {
                String value = field.stringValue();
                if (!StringUtil.isEmpty(value)) {
                    value = value.trim();
                    if (value.length() != 0) {
                        fieldMap.put(fieldName[i], value);
                    }
                }
            }
        }
        return map;
    }

    /**
     * 初始化方法
     */
    private void init() {
        this.minFreeCode = Character.MAX_VALUE + 1;
        this.base = new int[this.minFreeCode];
        this.check = new int[this.minFreeCode];
        this.from = new int[this.minFreeCode];
        this.length = new int[this.minFreeCode];
        for (int i = 0; i < this.minFreeCode; i++) {
            this.base[i] = Integer.MIN_VALUE;
            this.check[i] = Integer.MIN_VALUE;
        }
    }

    /**
     * 加载重点关注关键词数据。
     *
     * @param path    重点关注关键词数据文件路径
     * @param charset 字符集编码
     */
    private void loadAttentions(String path, String charset) {
        try {
            List<KeywordsContentObject> keywordsContentList = this.loadKeywords(path, charset);
            Map<String, TopPOIContentObject> keywordsContentMap = this.generateKeywordsContentMap();
            if (keywordsContentMap.size() >= 1) {
                keywordsContentList = this.sortKeywordsContent(keywordsContentMap, keywordsContentList);
            } else if (this.attentionsNeedSort && keywordsContentList.size() >= 1) {
                Collections.sort(keywordsContentList, this.keywordsContentComparator);
            }
            int size = keywordsContentList.size();
            if (size >= 1) {
                AbstractEruditeModelGenerator.LOGGER.debug(String.valueOf(size));
                this.buildDat(this.debugEnable ? this.buildKeywordsContent4Save(size, keywordsContentList) : this.buildKeywordsContent(size, keywordsContentList));
            }
        } catch (Exception e) {
            AbstractEruditeModelGenerator.LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 生成知识库模型中的关键词内容对象集合。
     *
     * @return 知识库模型中的关键词内容对象集合
     * @throws Exception
     */
    protected abstract Map<String, TopPOIContentObject> generateKeywordsContentMap() throws Exception;

    /**
     * 加载知识库模型中的关键词内容对象数据。
     *
     * @param path    知识库模型中的关键词内容对象数据文件路径
     * @param charset 字符集编码
     */
    private List<KeywordsContentObject> loadKeywords(String path, String charset) {
        List<KeywordsContentObject> keywordsContentList = new ArrayList<KeywordsContentObject>();
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(path), charset));
            String line = in.readLine();
            while (line != null) {
                String[] infos = CorrectConstants.EQUAL_REGEX.split(line, 0);
                if (infos.length <= 4) {
                    AbstractEruditeModelGenerator.LOGGER.error(line);
                    line = in.readLine();
                    continue;
                }
                keywordsContentList.add(new KeywordsContentObject(StringUtil.toSingleByteCharacter(StringUtil.toSimplifiedChinese(infos[0]).toLowerCase()), new TopPOIContentObject(infos[1], infos[2], this.getTopType(Byte.parseByte(infos[3])), Double.parseDouble(infos[4]))));
                line = in.readLine();
            }
            in.close();
            in = null;
        } catch (UnsupportedEncodingException e) {
            AbstractEruditeModelGenerator.LOGGER.error(e.getMessage(), e);
        } catch (FileNotFoundException e) {
            AbstractEruditeModelGenerator.LOGGER.error(e.getMessage(), e);
        } catch (IOException e) {
            AbstractEruditeModelGenerator.LOGGER.error(e.getMessage(), e);
        }
        return keywordsContentList;
    }

    /**
     * 识别头条类型编码所属头条类型
     *
     * @param topTypeCode 头条类型编码
     * @return 头条类型
     */
    private TopPOIType getTopType(byte topTypeCode) {
        if (TopPOIType.CATEGORY.getCode() == topTypeCode) {
            return TopPOIType.CATEGORY;
        } else if (TopPOIType.BRAND.getCode() == topTypeCode) {
            return TopPOIType.BRAND;
        } else {
            return TopPOIType.POI;
        }
    }

    /**
     * 对知识库模型中的关键词内容对象根据关键词进行升序排序。
     *
     * @param keywordsContentMap  未排序的知识库模型中关键词内容对象
     * @param keywordsContentList 用来收集知识库模型中关键词内容对象的列表
     * @return 已按关键词升序排序的知识库模型中关键词内容对象列表
     */
    private List<KeywordsContentObject> sortKeywordsContent(Map<String, TopPOIContentObject> keywordsContentMap, List<KeywordsContentObject> keywordsContentList) {
        Iterator<Entry<String, TopPOIContentObject>> keywordsContentIterator = keywordsContentMap.entrySet().iterator();
        while (keywordsContentIterator.hasNext()) {
            Entry<String, TopPOIContentObject> keywordsContentEntry = keywordsContentIterator.next();
            String keywords = keywordsContentEntry.getKey();
            keywordsContentList.add(new KeywordsContentObject(keywords.substring(0, keywords.length() - 6), keywordsContentEntry.getValue()));
        }
        keywordsContentMap.clear();
        Collections.sort(keywordsContentList, this.keywordsContentComparator);
        return keywordsContentList;
    }

    /**
     * 收集知识库模型中的关键词内容对象。
     *
     * @param id                 兴趣点ID
     * @param adcode             兴趣点所属行政区划的编码
     * @param score              兴趣点的综合分值
     * @param keywordsEntry      关键词词条信息
     * @param keywordsContentMap 收集知识库模型中关键词内容对象的集合
     */
    protected void collectKeywordsContent(String id, String adcode, double score, Entry<String, TopPOIType> keywordsEntry, Map<String, TopPOIContentObject> keywordsContentMap) {
        String keywords = keywordsEntry.getKey();
        TopPOIContentObject content = keywordsContentMap.get(keywords);
        if (content == null) {
            keywordsContentMap.put(keywords, new TopPOIContentObject(id, adcode, keywordsEntry.getValue(), score));
        } else if (content.getScore() < score) {
            content.setId(id);
            content.setAdcode(adcode);
            content.setTopType(keywordsEntry.getValue());
            content.setScore(score);
        }
    }

    /**
     * 知识库模型中关键词的作用域是否是全国。
     *
     * @return true为作用域是全国、false为作用域不是全国
     */
    protected abstract boolean keywordsScopeIsCountry();

    /**
     * 从给定兴趣点数据中获取名称。
     *
     * @param poi 给定兴趣点数据
     * @return 给定兴趣点数据的名称
     */
    protected abstract String getName(Map<String, Object> poi);

    /**
     * 获取选取同义词数量大小的最大限度。
     *
     * @param initChooseSynonymSizeLimit 初始选取同义词数量大小的最大限度
     * @return 选取同义词数量大小的最大限度
     */
    protected abstract int getChooseSynonymSizeLimit(int initChooseSynonymSizeLimit);

    /**
     * 根据语义解析结果生成指定名称的别名列表。
     *
     * @param name 指定的名称
     * @param qsp  语义解析结果
     * @return 指定名称的别名列表
     */
    protected abstract Set<String> generateAlias(String name, QSPResult qsp);

    /**
     * 生成指定兴趣点数据的所有知识库模型中关键词集合。
     *
     * @param poi    指定的兴趣点数据
     * @param adcode 生成知识库模型中关键词集合的行政区划编码作用域
     * @return 指定兴趣点数据的所有知识库模型中关键词集合
     */
    @SuppressWarnings("unchecked")
    protected Map<String, TopPOIType> generateKeywordsMap(Map<String, Object> poi, String adcode) {
        Map<String, TopPOIType> keywordsMap = new HashMap<String, TopPOIType>();
        Map<String, Object> brandMap = (Map<String, Object>) poi.get(Fields.BRAND.getName());
        if (brandMap != null) {
            Map<String, Object> brandNameMap = (Map<String, Object>) brandMap.get(Fields.NAME.getName());
            if (brandNameMap != null) {
                keywordsMap.putAll(this.list2Map((List<String>) brandNameMap.get(Fields.DEFAULT.getName()), TopPOIType.BRAND, this.defaultCountryAdcode));
            }
            Map<String, Object> brandAliasMap = (Map<String, Object>) brandMap.get(Fields.ALIAS.getName());
            if (brandAliasMap != null) {
                keywordsMap.putAll(this.list2Map((List<String>) brandAliasMap.get(Fields.DEFAULT.getName()), TopPOIType.BRAND, this.defaultCountryAdcode));
            }
        }
        Map<String, Object> category = (Map<String, Object>) poi.get(Fields.CATEGORY.getName());
        if (category != null) {
            category = (Map<String, Object>) category.get(Fields.NAME.getName());
        }
        if (category != null) {
            keywordsMap.putAll(this.list2Map((List<String>) category.get(Fields.DEFAULT.getName()), TopPOIType.CATEGORY, this.defaultCountryAdcode));
        }
        String name = this.getName(poi);
        if (!StringUtil.isEmpty(name)) {
            name = name.trim();
            if (!StringUtil.isEmpty(name)) {
                String cityName = null;
                Area area = this.areaAnalyser.getArea(adcode);
                if (area != null) {
                    cityName = area.getName();
                }
                if (StringUtil.isEmpty(cityName)) {
                    cityName = "中国";
                }
                Map<String, Object> parent = (Map<String, Object>) poi.get(Fields.PARENT.getName());
                if (parent != null) {
                    String countyId = (String) parent.get(Fields.COUNTY_ID.getName());
                    if (!StringUtil.isEmpty(countyId)) {
                        adcode = countyId;
                    }
                }
                if (this.keywordsScopeIsCountry() && !this.defaultCountryAdcode.equals(adcode)) {
                    adcode = this.defaultCountryAdcode;
                }
                Set<Entry<String, TopPOIType>> aliasSet = this.list2Map((List<String>) poi.get(Fields.ALIAS.getName()), TopPOIType.POI, adcode).entrySet();
                Iterator<Entry<String, TopPOIType>> aliasIterator = aliasSet.iterator();
                if (aliasIterator.hasNext()) {
                    int adcodeLength = adcode.length();
                    Entry<String, TopPOIType> aliaEntry = aliasIterator.next();
                    String alia = aliaEntry.getKey();
                    if (!StringUtil.isEmpty(alia)) {
                        int length = alia.length();
                        if (length > adcodeLength) {
                            String rawAlia = alia.substring(0, length - adcodeLength);
                            if (TypeAnalyzer.query(rawAlia).types.length == 0 && TagAnalyzer.query(rawAlia).tags.length == 0 && keywordsMap.get(new StringBuilder(rawAlia).append(this.defaultCountryAdcode).toString()) == null && keywordsMap.get(alia) == null) {
                                keywordsMap.put(alia, aliaEntry.getValue());
                            }
                        }
                    }
                    while (aliasIterator.hasNext()) {
                        aliaEntry = aliasIterator.next();
                        alia = aliaEntry.getKey();
                        if (!StringUtil.isEmpty(alia)) {
                            int length = alia.length();
                            if (length > adcodeLength) {
                                String rawAlia = alia.substring(0, length - adcodeLength);
                                if (TypeAnalyzer.query(rawAlia).types.length == 0 && TagAnalyzer.query(rawAlia).tags.length == 0 && keywordsMap.get(new StringBuilder(rawAlia).append(this.defaultCountryAdcode).toString()) == null && keywordsMap.get(alia) == null) {
                                    keywordsMap.put(alia, aliaEntry.getValue());
                                }
                            }
                        }
                    }
                    aliasSet.clear();
                }
                String key = name;
                keywordsMap.put(new StringBuilder(key).append(adcode).toString(), TopPOIType.POI);
                String[] names = CorrectConstants.SLASH_REGEX.split(key, 0);
                int length = names.length;
                if (length >= 2) {
                    int i = 1;
                    while (i < length) {
                        name = names[i++];
                        if (StringUtil.isEmpty(name)) {
                            continue;
                        }
                        name = name.trim();
                        if (StringUtil.isEmpty(name) || TypeAnalyzer.query(name).types.length != 0 || TagAnalyzer.query(name).tags.length != 0 || keywordsMap.get(new StringBuilder(name).append(this.defaultCountryAdcode).toString()) != null || keywordsMap.get(new StringBuilder(name).append(adcode).toString()) != null) {
                            continue;
                        }
                        keywordsMap.put(new StringBuilder(name).append(adcode).toString(), TopPOIType.POI);
                    }
                }
                QSPResult qsp = QSP.analysis(key, cityName);
                if (qsp != null) {
                    int i = 0;
                    int synonymSize = this.getChooseSynonymSizeLimit(this.chooseSynonymSizeLimit);
                    Iterator<String> synonyms = this.generateSynonyms(key, qsp).iterator();
                    while (i < synonymSize && synonyms.hasNext()) {
                        String synonym = synonyms.next();
                        if (!StringUtil.isEmpty(synonym)) {
                            synonym = synonym.trim();
                            if (StringUtil.isEmpty(synonym) || TypeAnalyzer.query(synonym).types.length != 0 || TagAnalyzer.query(synonym).tags.length != 0 || keywordsMap.get(new StringBuilder(synonym).append(this.defaultCountryAdcode).toString()) != null) {
                                continue;
                            }
                            synonym = new StringBuilder(synonym).append(adcode).toString();
                            if (keywordsMap.get(synonym) == null) {
                                keywordsMap.put(synonym, TopPOIType.POI);
                                ++i;
                            }
                        }
                    }
                    Iterator<String> alias = this.generateAlias(key, qsp).iterator();
                    while (alias.hasNext()) {
                        String alia = alias.next();
                        if (!StringUtil.isEmpty(alia)) {
                            alia = alia.trim();
                            if (StringUtil.isEmpty(alia) || TypeAnalyzer.query(alia).types.length != 0 || TagAnalyzer.query(alia).tags.length != 0 || keywordsMap.get(new StringBuilder(alia).append(this.defaultCountryAdcode).toString()) != null) {
                                continue;
                            }
                            alia = new StringBuilder(alia).append(adcode).toString();
                            if (keywordsMap.get(alia) == null) {
                                keywordsMap.put(alia, TopPOIType.POI);
                            }
                        }
                    }
                }
            }
        }
        return keywordsMap;
    }

    /**
     * 为POI名称生成所有同义词。
     *
     * @param name POI名称
     * @param qsp  语义解析结果
     * @return 生成好了的所有同义词集合
     */
    private Set<String> generateSynonyms(String name, QSPResult qsp) {
        Set<String> synonyms = new LinkedHashSet<String>();
        Map<String, String[]> synonymMap = /* this.appendSynonym( */qsp.generateSynonymsForSearcher()/* , name) */;
        if (null == synonymMap || synonymMap.size() == 0) {
            return synonyms;
        }
        synonymMap = this.filterSynonymByStem(synonymMap);
        Iterator<Entry<String, String[]>> synonymIterator = synonymMap.entrySet().iterator();
        while (synonymIterator.hasNext() && synonyms.size() <= this.generateSynonymSizeLimit) {
            Entry<String, String[]> synonymEntry = synonymIterator.next();
            String stem = synonymEntry.getKey();
            String[] values = synonymEntry.getValue();
            int length = values.length;
            Set<String> currSynonyms = new LinkedHashSet<String>();
            for (int i = 0; i < length; i++) {
                String value = values[i];
                currSynonyms.add(name.replace(stem, value));
                Iterator<String> tempSynonyms = synonyms.iterator();
                while (tempSynonyms.hasNext()) {
                    currSynonyms.add(tempSynonyms.next().replace(stem, value));
                }
            }
            synonyms.addAll(currSynonyms);
        }
        return synonyms;
    }

    /**
     * 追加大学校区同义词词干相关的同义词。
     *
     * @param synonymMap 原有同义词集合
     * @param name       POI名称
     * @return 追加后的同义词集合
     */
    @SuppressWarnings("unused")
    private Map<String, String[]> appendSynonym(Map<String, String[]> synonymMap, String name) {
        Matcher matcher = CorrectConstants.SPECIAL_UNIVERSITY_CAMPUS_REGEX.matcher(name);
        if (matcher.find()) {
            Map<String, String[]> finalSynonymMap = new HashMap<String, String[]>();
            String stem = matcher.group(1);
            int index = stem.indexOf("校");
            finalSynonymMap.put(stem, new String[]{index >= 1 ? new StringBuilder(stem.substring(0, index)).append('区').toString() : new StringBuilder(stem.substring(0, stem.length() - 1)).append("校区").toString()});
            while (matcher.find()) {
                stem = matcher.group(1);
                String[] synonyms = finalSynonymMap.get(stem);
                index = stem.indexOf("校");
                String synonym = index >= 1 ? new StringBuilder(stem.substring(0, index)).append('区').toString() : new StringBuilder(stem.substring(0, stem.length() - 1)).append("校区").toString();
                if (synonyms == null) {
                    synonyms = new String[]{synonym};
                } else {
                    int length = synonyms.length;
                    String[] tempSynonyms = new String[length + 1];
                    System.arraycopy(synonyms, 0, tempSynonyms, 0, length);
                    tempSynonyms[length] = synonym;
                    synonyms = tempSynonyms;
                }
                finalSynonymMap.put(stem, synonyms);
            }
            if (synonymMap != null && synonymMap.size() >= 1) {
                Iterator<Entry<String, String[]>> synonymIterator = synonymMap.entrySet().iterator();
                while (synonymIterator.hasNext()) {
                    Entry<String, String[]> synonymEntry = synonymIterator.next();
                    stem = synonymEntry.getKey();
                    String[] synonyms = finalSynonymMap.get(stem);
                    if (synonyms == null) {
                        finalSynonymMap.put(stem, synonymEntry.getValue());
                    }
                }
            }
            synonymMap = finalSynonymMap;
        }
        matcher = CorrectConstants.TOWN_REGEX.matcher(name);
        if (matcher.find()) {
            Map<String, String[]> finalSynonymMap = new HashMap<String, String[]>();
            String stem = matcher.group(2);
            finalSynonymMap.put(stem, new String[]{stem.endsWith("乡") ? "镇" : "乡"});
            while (matcher.find()) {
                stem = matcher.group(2);
                String[] synonyms = finalSynonymMap.get(stem);
                String synonym = stem.endsWith("乡") ? "镇" : "乡";
                if (synonyms == null) {
                    synonyms = new String[]{synonym};
                } else {
                    int length = synonyms.length;
                    String[] tempSynonyms = new String[length + 1];
                    System.arraycopy(synonyms, 0, tempSynonyms, 0, length);
                    tempSynonyms[length] = synonym;
                    synonyms = tempSynonyms;
                }
                finalSynonymMap.put(stem, synonyms);
            }
            if (synonymMap != null && synonymMap.size() >= 1) {
                Iterator<Entry<String, String[]>> synonymIterator = synonymMap.entrySet().iterator();
                while (synonymIterator.hasNext()) {
                    Entry<String, String[]> synonymEntry = synonymIterator.next();
                    stem = synonymEntry.getKey();
                    String[] synonyms = finalSynonymMap.get(stem);
                    if (synonyms == null) {
                        finalSynonymMap.put(stem, synonymEntry.getValue());
                    }
                }
            }
            synonymMap = finalSynonymMap;
        }
        return synonymMap;
    }

    /**
     * 根据原有同义词集合中的词干过滤同义词集合。
     *
     * @param candidateMap 原有同义词集合
     * @return 过滤后的同义词集合
     */
    private Map<String, String[]> filterSynonymByStem(Map<String, String[]> candidateMap) {
        int size = candidateMap.size();
        if (size <= 1) {
            return candidateMap;
        }
        String[] candidates = candidateMap.keySet().toArray(new String[size]);
        int i = 0;
        Map<String, String[]> synonymMap = new TreeMap<String, String[]>(CorrectConstants.STRING_LENGTH_COMPARATOR);
        while (i < size) {
            int j = 0;
            String candidate = candidates[i];
            while (j < size) {
                if (j != i && candidates[j].indexOf(candidate) >= 0) {
                    break;
                } else {
                    ++j;
                }
            }
            if (j >= size) {
                synonymMap.put(candidate, candidateMap.get(candidate));
            }
            ++i;
        }
        candidateMap = null;
        candidates = null;
        return synonymMap;
    }

    /**
     * 将指定的列表转换成结合。
     *
     * @param list 指定的列表
     * @return 转换好了的集合
     */
    private Map<String, TopPOIType> list2Map(List<String> list, TopPOIType topType, String adcode) {
        Map<String, TopPOIType> map = new HashMap<String, TopPOIType>();
        if (list == null) {
            return map;
        }
        int i = 0;
        int size = list.size();
        StringBuilder key = new StringBuilder(adcode);
        int length = key.length();
        while (i < size) {
            String value = list.get(i++);
            if (StringUtil.isEmpty(value)) {
                continue;
            }
            value = value.trim();
            if (StringUtil.isEmpty(value)) {
                continue;
            }
            key.insert(0, StringUtil.toSingleByteCharacter(StringUtil.toSimplifiedChinese(value).toLowerCase()));
            if (map.get(key.toString()) != null) {
                key.delete(0, key.length() - length);
                continue;
            }
            map.put(key.toString(), topType);
            key.delete(0, key.length() - length);
        }
        key.delete(0, key.length());
        return map;
    }

    /**
     * 根据按关键词升序排序后的知识库模型中关键词内容对象列表构建Trie树索引结构。
     *
     * @param size                知识库模型中关键词内容对象列表大小
     * @param keywordsContentList 按关键词升序排序后的知识库模型中关键词内容对象列表
     * @return 构建好了的Trie树索引结构
     */
    private LinkedList<TrieNode4CorrectObject> buildKeywordsContent(int size, List<KeywordsContentObject> keywordsContentList) {
        this.content = new TopPOIContentObject[size];
        this.element = new int[size];
        LinkedList<TrieNode4CorrectObject> trieTree = new LinkedList<TrieNode4CorrectObject>();
        int i = 0;
        KeywordsContentObject keywordsContent = keywordsContentList.get(i);
        this.content[i] = keywordsContent.getContent();
        String lastIndexWord = keywordsContent.getKeywords();
        char currFirstChar = lastIndexWord.charAt(0);
        this.characterFrequencyMap.put(Character.valueOf(currFirstChar), Integer.valueOf(1));
        String lastFirstWord = String.valueOf(currFirstChar);
        TrieNode4CorrectObject lastTree = this.initTrieTree(lastIndexWord, i++);
        while (i < size) {
            keywordsContent = keywordsContentList.get(i);
            this.content[i] = keywordsContent.getContent();
            String currIndexWord = keywordsContent.getKeywords();
            if (currIndexWord.startsWith(lastFirstWord)) {
                this.perfectTrieTree(currIndexWord, lastIndexWord.length(), i++, lastTree);
            } else {
                trieTree.add(lastTree);
                lastIndexWord = currIndexWord;
                currFirstChar = lastIndexWord.charAt(0);
                Character character = Character.valueOf(currFirstChar);
                this.characterFrequencyMap.put(character, this.countFrequency(character));
                lastFirstWord = String.valueOf(currFirstChar);
                lastTree = this.initTrieTree(lastIndexWord, i++);
            }
        }
        trieTree.add(lastTree);
        keywordsContentList.clear();
        return trieTree;
    }

    /**
     * 调试模式下（持久化构建知识库模型的关键词信息），根据按关键词升序排序后的知识库模型中关键词内容对象列表构建Trie树索引结构
     *
     * @param size                知识库模型中关键词内容对象列表大小
     * @param keywordsContentList 按关键词升序排序后的知识库模型中关键词内容对象列表
     * @return 构建好了的Trie树索引结构
     * @throws IOException
     */
    private LinkedList<TrieNode4CorrectObject> buildKeywordsContent4Save(int size, List<KeywordsContentObject> keywordsContentList) throws IOException {
        File file = new File(this.config.getConfig("config.erudite.debug.path", CorrectConstants.DEFAULT_CONFIG_ERUDITE_DEBUG_PATH));
        if (file.exists()) {
            file.delete();
        }
        BufferedWriter debugOut = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), this.charset));
        file = new File(this.config.getConfig("config.erudite.persistence.path", CorrectConstants.DEFAULT_CONFIG_ERUDITE_PERSISTENCE_PATH));
        if (file.exists()) {
            file.delete();
        }
        BufferedWriter persistenceOut = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), this.charset));
        file = null;
        this.content = new TopPOIContentObject[size];
        this.element = new int[size];
        LinkedList<TrieNode4CorrectObject> trieTree = new LinkedList<TrieNode4CorrectObject>();
        int i = 0;
        KeywordsContentObject keywordsContent = keywordsContentList.get(i);
        TopPOIContentObject content = keywordsContent.getContent();
        this.content[i] = content;
        String lastIndexWord = keywordsContent.getKeywords();
        char currFirstChar = lastIndexWord.charAt(0);
        this.characterFrequencyMap.put(Character.valueOf(currFirstChar), Integer.valueOf(1));
        String lastFirstWord = String.valueOf(currFirstChar);
        TrieNode4CorrectObject lastTree = this.initTrieTree(lastIndexWord, i++, debugOut);
        StringBuilder line = new StringBuilder(lastIndexWord);
        line.append('=').append(content.getId()).append('=').append(content.getAdcode()).append('=').append(content.getTopType().getCode()).append('=').append(content.getScore());
        persistenceOut.write(line.toString());
        line.delete(0, line.length());
        persistenceOut.newLine();
        while (i < size) {
            keywordsContent = keywordsContentList.get(i);
            content = keywordsContent.getContent();
            this.content[i] = content;
            String currIndexWord = keywordsContent.getKeywords();
            line.append(currIndexWord).append('=').append(content.getId()).append('=').append(content.getAdcode()).append('=').append(content.getTopType().getCode()).append('=').append(content.getScore());
            persistenceOut.write(line.toString());
            line.delete(0, line.length());
            persistenceOut.newLine();
            if (currIndexWord.startsWith(lastFirstWord)) {
                this.perfectTrieTree(currIndexWord, lastIndexWord.length(), i++, lastTree, debugOut);
            } else {
                trieTree.add(lastTree);
                lastIndexWord = currIndexWord;
                currFirstChar = lastIndexWord.charAt(0);
                Character character = Character.valueOf(currFirstChar);
                this.characterFrequencyMap.put(character, this.countFrequency(character));
                lastFirstWord = String.valueOf(currFirstChar);
                lastTree = this.initTrieTree(lastIndexWord, i++, debugOut);
            }
        }
        persistenceOut.flush();
        persistenceOut.close();
        persistenceOut = null;
        debugOut.flush();
        debugOut.close();
        debugOut = null;
        trieTree.add(lastTree);
        keywordsContentList.clear();
        return trieTree;
    }

    /**
     * 计算给定字符的频率。
     *
     * @param character 给定的字符
     * @return 给定字符的频率
     */
    private Integer countFrequency(Character character) {
        Integer frequency = this.characterFrequencyMap.get(character);
        if (frequency == null) {
            frequency = Integer.valueOf(1);
        } else {
            frequency = Integer.valueOf(frequency.intValue() + 1);
        }
        return frequency;
    }

    /**
     * 使用输入的关键词初始化生成一棵Trie树，这棵Trie树的高度就是输入关键词的字符数，也就是说这棵Trie树就是一个链表。
     *
     * @param indexWord 输入的关键词
     * @param from      输入关键词在知识库模型中的位置索引
     * @return 初始化生成的一棵Trie树，这棵Trie树的高度就是输入关键词的字符数，也就是说这棵Trie树就是一个链表
     */
    private TrieNode4CorrectObject initTrieTree(String indexWord, int from) {
        int i = indexWord.length();
        char key = indexWord.charAt(--i);
        Character character = Character.valueOf(key);
        this.characterFrequencyMap.put(character, this.countFrequency(character));
        TrieNode4CorrectObject trieTree = new TrieNode4CorrectObject(key, from);
        trieTree.setCode(from);
        while (i >= 1) {
            TrieNode4CorrectObject tempTree = trieTree;
            key = indexWord.charAt(--i);
            character = Character.valueOf(key);
            this.characterFrequencyMap.put(character, this.countFrequency(character));
            trieTree = new TrieNode4CorrectObject(key, from);
            List<TrieNode4CorrectObject> children = (List<TrieNode4CorrectObject>) trieTree.getChildren();
            if (children == null) {
                children = new ArrayList<TrieNode4CorrectObject>();
            }
            children.add(tempTree);
            trieTree.setChildren(children);
        }
        return trieTree;
    }

    /**
     * 使用输入的关键词初始化生成一棵Trie树，这棵Trie树的高度就是输入关键词的字符数，也就是说这棵Trie树就是一个链表。
     *
     * @param indexWord 输入的关键词
     * @param from      输入关键词在知识库模型中的位置索引
     * @param debugOut  调试模式下持久化构建知识库模型关键词信息的输出流
     * @return 初始化生成的一棵Trie树，这棵Trie树的高度就是输入关键词的字符数，也就是说这棵Trie树就是一个链表
     * @throws IOException
     */
    private TrieNode4CorrectObject initTrieTree(String indexWord, int from, BufferedWriter debugOut) throws IOException {
        int i = indexWord.length();
        char key = indexWord.charAt(--i);
        Character character = Character.valueOf(key);
        this.characterFrequencyMap.put(character, this.countFrequency(character));
        TrieNode4CorrectObject trieTree = new TrieNode4CorrectObject(key, from);
        trieTree.setCode(from);
        debugOut.write(new StringBuilder(indexWord).append('=').append(trieTree.getFrom()).append('=').append((char) trieTree.getKey()).toString());
        debugOut.newLine();
        while (i >= 1) {
            TrieNode4CorrectObject tempTree = trieTree;
            key = indexWord.charAt(--i);
            character = Character.valueOf(key);
            this.characterFrequencyMap.put(character, this.countFrequency(character));
            trieTree = new TrieNode4CorrectObject(key, from);
            List<TrieNode4CorrectObject> children = (List<TrieNode4CorrectObject>) trieTree.getChildren();
            if (children == null) {
                children = new ArrayList<TrieNode4CorrectObject>();
            }
            children.add(tempTree);
            trieTree.setChildren(children);
        }
        return trieTree;
    }

    /**
     * 使用输入的关键词字符编码完善当前Trie树节点。
     *
     * @param isEnd       输入字符是否是关键词的末尾字符，true为是末尾字符、false为不是末尾字符
     * @param tempKey     输入的关键词字符编码
     * @param from        输入字符所属关键词在知识库模型中的位置索引
     * @param treePointer 待完善的当前Trie树节点
     * @return 输入关键词字符编码对应的Trie树节点
     */
    private TrieNode4CorrectObject perfectTrieTree(boolean isEnd, int tempKey, int from, TrieNode4CorrectObject treePointer) {
        TrieNode4CorrectObject tempTree = new TrieNode4CorrectObject(tempKey, from);
        if (isEnd) {
            tempTree.setCode(from);
        }
        List<TrieNode4CorrectObject> children = (List<TrieNode4CorrectObject>) treePointer.getChildren();
        if (children == null || children.size() <= 0) {
            if (children == null) {
                children = new ArrayList<TrieNode4CorrectObject>();
            }
            children.add(tempTree);
        } else {
            int j = Collections.binarySearch(children, tempTree, this.trieNodeComparator);
            if (j >= 0) {
                tempTree = children.get(j);
                tempTree.setLength(tempTree.getLength() + 1);
            } else {
                children.add(tempTree);
            }
        }
        treePointer.setChildren(children);
        treePointer = tempTree;
        return treePointer;
    }

    /**
     * 使用输入的关键词完善当前Trie树
     *
     * @param indexWord 输入的关键词
     * @param skip      上一个已构建完关键词的长度
     * @param from      输入关键词在知识库模型中的位置索引
     * @param currTree  待完善的当前Trie树
     */
    private void perfectTrieTree(String indexWord, int skip, int from, TrieNode4CorrectObject currTree) {
        if (StringUtil.isEmpty(indexWord)) {
            return;
        }
        int i = 0;
        if (currTree == null) {
            char key = indexWord.charAt(i);
            Character character = Character.valueOf(key);
            this.characterFrequencyMap.put(character, this.countFrequency(character));
            currTree = new TrieNode4CorrectObject(key, from);
        } else {
            currTree.setLength(currTree.getLength() + 1);
        }
        TrieNode4CorrectObject treePointer = currTree;
        int tempFrom = treePointer.getFrom();
        if (i++ >= skip && (tempFrom < 0 || tempFrom > from)) {
            treePointer.setFrom(from);
        }
        int length = indexWord.length();
        while (i < length) {
            char key = indexWord.charAt(i);
            Character character = Character.valueOf(key);
            this.characterFrequencyMap.put(character, this.countFrequency(character));
            treePointer = this.perfectTrieTree(i + 1 == length, key, from, treePointer);
            tempFrom = treePointer.getFrom();
            if (i++ >= skip && (tempFrom < 0 || tempFrom > from)) {
                treePointer.setFrom(from);
            }
        }
    }

    /**
     * 使用输入的关键词完善当前Trie树
     *
     * @param indexWord 输入的关键词
     * @param skip      上一个已构建完关键词的长度
     * @param from      输入关键词在知识库模型中的位置索引
     * @param currTree  待完善的当前Trie树
     * @param debugOut  调试模式下持久化构建知识库模型关键词信息的输出流
     */
    private void perfectTrieTree(String indexWord, int skip, int from, TrieNode4CorrectObject currTree, BufferedWriter debugOut) throws IOException {
        if (StringUtil.isEmpty(indexWord)) {
            return;
        }
        int i = 0;
        if (currTree == null) {
            char key = indexWord.charAt(i);
            Character character = Character.valueOf(key);
            this.characterFrequencyMap.put(character, this.countFrequency(character));
            currTree = new TrieNode4CorrectObject(key, from);
        } else {
            currTree.setLength(currTree.getLength() + 1);
        }
        TrieNode4CorrectObject treePointer = currTree;
        int tempFrom = treePointer.getFrom();
        if (i++ >= skip && (tempFrom < 0 || tempFrom > from)) {
            treePointer.setFrom(from);
        }
        int length = indexWord.length();
        while (i < length) {
            char key = indexWord.charAt(i);
            Character character = Character.valueOf(key);
            this.characterFrequencyMap.put(character, this.countFrequency(character));
            treePointer = this.perfectTrieTree(i + 1 == length, key, from, treePointer);
            tempFrom = treePointer.getFrom();
            if (i++ >= skip && (tempFrom < 0 || tempFrom > from)) {
                treePointer.setFrom(from);
            }
        }
        debugOut.write(new StringBuilder(indexWord).append('=').append(treePointer.getFrom()).append('=').append((char) treePointer.getKey()).toString());
        debugOut.newLine();
    }

    /**
     * 双倍扩容双数组Trie树（DAT）数据结构，DAT树的结构是：一个DAT对象包含一个base数组、一个check数组、一个from数组和一个length数组，base数组和check数组共同描述了DAT树的结构，from数组存储了每个节点在知识库模型中的开始位置，length数组存储了以从树根到当前节点为止为前缀的字符串在知识库模型中的作用域长度
     *
     * @param capacity 当前容量
     * @param base     当前base数组
     * @param check    当前check数组
     * @param from     当前from数组
     * @param length   当前length数组
     * @return 扩容后的DAT索引对象
     */
    private Index4CorrectObject dilatate(int capacity, int[] base, int[] check, int[] from, int[] length) {
        int[] oldBase = base;
        int[] oldCheck = check;
        int[] oldFrom = from;
        int[] oldLength = length;
        int newCapacity = 2 * capacity;
        base = new int[newCapacity];
        check = new int[newCapacity];
        from = new int[newCapacity];
        length = new int[newCapacity];
        System.arraycopy(oldBase, 0, base, 0, capacity);
        System.arraycopy(oldCheck, 0, check, 0, capacity);
        System.arraycopy(oldFrom, 0, from, 0, capacity);
        System.arraycopy(oldLength, 0, length, 0, capacity);
        oldBase = null;
        oldCheck = null;
        oldFrom = null;
        oldLength = null;
        int i = capacity;
        while (i < newCapacity) {
            base[i] = Integer.MIN_VALUE;
            check[i] = Integer.MIN_VALUE;
            from[i] = 0;
            length[i++] = 0;
        }
        return new Index4CorrectObject(newCapacity, base, check, from, length);
    }

    /**
     * 生成最小可用编码下的双数组Trie树（DAT）索引结构，DAT树的结构是：一个DAT对象包含一个base数组、一个check数组、一个from数组和一个length数组，base数组和check数组共同描述了DAT树的结构，from数组存储了每个节点在知识库模型中的开始位置，length数组存储了以从树根到当前节点为止为前缀的字符串在知识库模型中的作用域长度
     *
     * @param currCode 编码的当前起始位置
     * @param capacity 当前容量
     * @param base     当前base数组
     * @param check    当前check数组
     * @param from     当前from数组
     * @param length   当前length数组
     * @return 最小可用编码下的双数组Trie树（DAT）索引结构
     */
    private MinFreeCodeIndexObject generateFreeCode(int currCode, int capacity, int[] base, int[] check, int[] from, int[] length) {
        while (currCode < capacity) {
            if (check[currCode] <= Integer.MIN_VALUE) {
                break;
            }
            ++currCode;
        }
        if (currCode >= capacity) {
            return new MinFreeCodeIndexObject(capacity, this.dilatate(capacity, base, check, from, length));
        } else {
            return new MinFreeCodeIndexObject(currCode, null);
        }
    }

    /**
     * 生成最小可用编码下base值的双数组Trie树（DAT）索引结构，DAT树的结构是：一个DAT对象包含一个base数组、一个check数组、一个from数组和一个length数组，base数组和check数组共同描述了DAT树的结构，from数组存储了每个节点在知识库模型中的开始位置，length数组存储了以从树根到当前节点为止为前缀的字符串在知识库模型中的作用域长度
     *
     * @param size        子节点数量
     * @param children    子节点列表
     * @param minFreeCode 最小可用编码
     * @param capacity    容量
     * @param base        base数组
     * @param check       check数组
     * @param from        from数组
     * @param length      length数组
     * @return 最小可用编码下base值的双数组Trie树（DAT）索引结构
     */
    private MinFreeCodeIndexObject generateBaseValue(int size, List<TrieNode4CorrectObject> children, int minFreeCode, int capacity, int[] base, int[] check, int[] from, int[] length) {
        Index4CorrectObject index = null;
        int i = 0;
        int firstKey = children.get(i++).getKey();
        int baseValue = minFreeCode - firstKey;
        while (i < size) {
            int tempCode = baseValue + children.get(i).getKey();
            while (tempCode >= capacity) {
                index = this.dilatate(capacity, base, check, from, length);
                capacity = index.getCapacity();
                base = index.getBase();
                check = index.getCheck();
                from = index.getFrom();
                length = index.getLength();
            }
            if (check[tempCode] > Integer.MIN_VALUE) {
                i = 1;
                MinFreeCodeIndexObject codeIndex = this.generateFreeCode(baseValue + firstKey + 1, capacity, base, check, from, length);
                index = (Index4CorrectObject) codeIndex.getIndex();
                if (index != null) {
                    capacity = index.getCapacity();
                    base = index.getBase();
                    check = index.getCheck();
                    from = index.getFrom();
                    length = index.getLength();
                }
                baseValue = codeIndex.getCode() - firstKey;
            } else {
                ++i;
            }
        }
        return new MinFreeCodeIndexObject(baseValue, index);
    }

    /**
     * 使用输入的Trie树索引结构构建双数组Trie树（DAT）索引结构，DAT树的结构是：一个DAT对象包含一个base数组、一个check数组、一个from数组和一个length数组，base数组和check数组共同描述了DAT树的结构，from数组存储了每个节点在知识库模型中的开始位置，length数组存储了以从树根到当前节点为止为前缀的字符串在知识库模型中的作用域长度
     *
     * @param trieTree 输入的Trie树索引结构
     * @return 构建好了的双数组Trie树（DAT）索引结构
     */
    private int buildDat(LinkedList<TrieNode4CorrectObject> trieTree) {
        this.init();
        for (TrieNode4CorrectObject firstTrieNode : trieTree) {
            int code = firstTrieNode.getCode();
            if (code >= 0) {
                int key = firstTrieNode.getKey();
                this.element[code] = key;
                firstTrieNode.setCode(key);
            } else {
                firstTrieNode.setCode(firstTrieNode.getKey());
            }
        }
        int capacity = this.minFreeCode;
        Collections.sort(trieTree, this.childrenNumComparator);
        int i = trieTree.size();
        int j = 0;
        while (trieTree.size() > 0) {
            // 获得待处理节点，同时在容器中移除此节点。
            TrieNode4CorrectObject node = trieTree.pollFirst();
            int code = node.getCode();
            this.from[code] = node.getFrom();
            this.length[code] = node.getLength();
            if (node.getChildren() != null) {
                List<TrieNode4CorrectObject> children = (List<TrieNode4CorrectObject>) node.getChildren();
                int size = children.size();
                if (size >= 1) {
                    while (this.minFreeCode >= capacity) {
                        Index4CorrectObject index = this.dilatate(capacity, this.base, this.check, this.from, this.length);
                        capacity = index.getCapacity();
                        this.base = index.getBase();
                        this.check = index.getCheck();
                        this.from = index.getFrom();
                        this.length = index.getLength();
                    }
                    // 获得DAT数组中最小可用位移
                    MinFreeCodeIndexObject codeIndex = this.generateBaseValue(size, children, this.minFreeCode, capacity, this.base, this.check, this.from, this.length);
                    Index4CorrectObject index = (Index4CorrectObject) codeIndex.getIndex();
                    if (index != null) {
                        capacity = index.getCapacity();
                        this.base = index.getBase();
                        this.check = index.getCheck();
                        this.from = index.getFrom();
                        this.length = index.getLength();
                    }
                    int baseValue = codeIndex.getCode();
                    this.base[code] = baseValue;
                    j = j + size;
                    // 添加未处理节点到处理容器中
                    int k = 0;
                    while (k < size) {
                        TrieNode4CorrectObject child = children.get(k++);
                        int childCode = baseValue + child.getKey();
                        this.check[childCode] = code;
                        int elementIndex = child.getCode();
                        if (elementIndex >= 0) {
                            this.element[elementIndex] = childCode;
                        }
                        child.setCode(childCode);
                        trieTree.add(child);
                    }
                    codeIndex = this.generateFreeCode(this.minFreeCode, capacity, this.base, this.check, this.from, this.length);
                    index = (Index4CorrectObject) codeIndex.getIndex();
                    if (index != null) {
                        capacity = index.getCapacity();
                        this.base = index.getBase();
                        this.check = index.getCheck();
                        this.from = index.getFrom();
                        this.length = index.getLength();
                    }
                    this.minFreeCode = codeIndex.getCode();
                }
            }
            if (--i <= 0) {
                Collections.sort(trieTree, this.childrenNumComparator);
                i = j;
                j = 0;
            }
        }
        i = capacity - 1;
        while (i >= 0) {
            if (this.check[i] <= Integer.MIN_VALUE) {
                --i;
            } else {
                break;
            }
        }
        capacity = i + 1;
        int codeCapacity = capacity + Character.MAX_VALUE + 1;
        int[] finalBase = new int[codeCapacity];
        int[] finalCheck = new int[codeCapacity];
        int[] finalFrom = new int[capacity];
        int[] finalLength = new int[capacity];
        int currCapacity = this.base.length;
        if (currCapacity >= codeCapacity) {
            System.arraycopy(this.base, 0, finalBase, 0, codeCapacity);
            System.arraycopy(this.check, 0, finalCheck, 0, codeCapacity);
        } else {
            System.arraycopy(this.base, 0, finalBase, 0, currCapacity);
            System.arraycopy(this.check, 0, finalCheck, 0, currCapacity);
            while (currCapacity < codeCapacity) {
                finalBase[currCapacity] = Integer.MIN_VALUE;
                finalCheck[currCapacity++] = Integer.MIN_VALUE;
            }
        }
        System.arraycopy(this.from, 0, finalFrom, 0, capacity);
        System.arraycopy(this.length, 0, finalLength, 0, capacity);
        this.base = finalBase;
        this.check = finalCheck;
        this.from = finalFrom;
        this.length = finalLength;
        i = 1;
        int size = this.element.length;
        while (i < size) {
            if (this.element[i] == 0) {
                this.element[i] = this.element[i - 1];
            }
            ++i;
        }
        i = 0;
        while (i <= Character.MAX_VALUE) {
            if (this.base[i] <= Integer.MIN_VALUE) {
                this.base[i] = 0;
            }
            if (this.check[i] <= Integer.MIN_VALUE) {
                this.check[i] = 0;
            }
            ++i;
        }
        return capacity;
    }

    /**
     * 序列化双数组Trie树（DAT）数据结构写入到索引文件中，DAT的结构是：一个DAT对象包含一个base数组、一个check数组、一个from数组和一个length数组，base数组和check数组共同描述了DAT树的结构，from数组存储了每个节点在知识库模型中的开始位置，length数组存储了以从树根到当前节点为止为前缀的字符串在知识库模型中的作用域长度
     */
    public void write() {
        StringBuilder path = new StringBuilder(FileUtil.dirPathStandard(this.config.getConfig("config.erudite.model.path", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_PATH)));
        File indexFile = new File(path.toString());
        if (indexFile.exists()) {
            FileUtil.deleteFile(indexFile);
        }
        indexFile.mkdir();
        indexFile = null;
        int baseLength = path.length();
        path.append(this.config.getConfig("config.erudite.model.character.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_CHARACTER_NAME));
        boolean mode = Boolean.parseBoolean(this.config.getConfig("config.erudite.model.mode", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_MODE));
        try {
            FileOutputStream out = new FileOutputStream(path.toString());
            path.delete(baseLength, path.length());
            int size = this.characterFrequencyMap.size();
            ByteBuffer data = ByteBuffer.allocate(size * 6 + 4);
            Iterator<Entry<Character, Integer>> characterFrequencyIterator = this.characterFrequencyMap.entrySet().iterator();
            data.putInt(size);
            while (characterFrequencyIterator.hasNext()) {
                Entry<Character, Integer> characterFrequencyEntry = characterFrequencyIterator.next();
                data.putChar(characterFrequencyEntry.getKey().charValue());
                data.putInt(characterFrequencyEntry.getValue().intValue());
            }
            this.characterFrequencyMap.clear();
            this.characterFrequencyMap = null;
            out.write(data.array());
            out.flush();
            out.close();

            path.append(this.config.getConfig("config.erudite.model.element.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_ELEMENT_NAME));
            out = new FileOutputStream(path.toString());
            path.delete(baseLength, path.length());
            size = this.element.length;
            data = ByteBuffer.allocate(size * 4 + 4);
            data.putInt(size);
            int i = 0;
            while (i < size) {
                data.putInt(this.element[i++]);
            }
            this.element = null;
            out.write(data.array());
            out.flush();
            out.close();

            path.append(this.config.getConfig("config.erudite.model.content.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_CONTENT_NAME));
            out = new FileOutputStream(path.toString());
            path.delete(baseLength, path.length());
            size = this.content.length;
            data = ByteBuffer.allocate(4);
            data.putInt(size);
            out.write(data.array());
            i = 0;
            if (mode) {
                while (i < size) {
                    TopPOIContentObject content = this.content[i];
                    byte[] id = content.getId().getBytes(this.charset);
                    int length = id.length;
                    data = ByteBuffer.allocate(length + 3);
                    data.putShort((short) length);
                    data.put(id);
                    data.put(content.getTopType().getCode());
                    out.write(data.array());
                    byte[] adcode = content.getAdcode().getBytes(this.charset);
                    length = adcode.length;
                    data = ByteBuffer.allocate(length + 1);
                    data.put((byte) length);
                    data.put(adcode);
                    out.write(data.array());
                    content = null;
                    this.content[i++] = null;
                    id = null;
                    adcode = null;
                }
            } else {
                long indexPosition = 4L;
                long contentPosition = size * 9L + 4L;
                while (i < size) {
                    TopPOIContentObject content = this.content[i];
                    data = ByteBuffer.allocate(9);
                    data.putLong(contentPosition);
                    data.put(content.getTopType().getCode());
                    out.getChannel().position(indexPosition);
                    out.write(data.array());
                    indexPosition = indexPosition + 9L;
                    byte[] id = content.getId().getBytes(this.charset);
                    int idLength = id.length;
                    byte[] adcode = content.getAdcode().getBytes(this.charset);
                    int adcodeLength = adcode.length;
                    int capacity = idLength + adcodeLength + 3;
                    data = ByteBuffer.allocate(capacity);
                    data.putShort((short) idLength);
                    data.put(id);
                    data.put((byte) adcodeLength);
                    data.put(adcode);
                    out.getChannel().position(contentPosition);
                    out.write(data.array());
                    content = null;
                    this.content[i++] = null;
                    id = null;
                    adcode = null;
                    contentPosition = contentPosition + capacity;
                }
            }
            this.content = null;
            out.flush();
            out.close();

            size = this.from.length;
            i = 0;
            data = ByteBuffer.allocate(size * 8 + 4);
            data.putInt(size);
            while (i < size) {
                data.putInt(this.from[i]);
                data.putInt(this.length[i++]);
            }
            this.from = null;
            this.length = null;
            path.append(this.config.getConfig("config.erudite.model.range.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_RANGE_NAME));
            out = new FileOutputStream(path.toString());
            path.delete(baseLength, path.length());
            out.write(data.array());
            out.flush();
            out.close();

            size = this.base.length;
            data = ByteBuffer.allocate(size * 8 + 4);
            data.putInt(size);
            i = 0;
            while (i < size) {
                data.putInt(this.base[i]);
                data.putInt(this.check[i++]);
            }
            this.base = null;
            this.check = null;
            path.append(this.config.getConfig("config.erudite.model.code.name", CorrectConstants.DEFAULT_CONFIG_ERUDITE_MODEL_CODE_NAME));
            out = new FileOutputStream(path.toString());
            path.delete(baseLength, path.length());
            out.write(data.array());
            out.flush();
            out.close();
            out = null;
        } catch (FileNotFoundException e) {
            AbstractEruditeModelGenerator.LOGGER.error(e.getMessage(), e);
        } catch (UnsupportedEncodingException e) {
            AbstractEruditeModelGenerator.LOGGER.error(e.getMessage(), e);
        } catch (IOException e) {
            AbstractEruditeModelGenerator.LOGGER.error(e.getMessage(), e);
        }
        path.delete(0, path.length());
        path = null;
    }

    /**
     * 销毁已申请的资源
     */
    protected void destroy() {
        this.config = null;
        this.charset = null;
        this.defaultCountryAdcode = null;
        this.base = null;
        this.check = null;
        this.from = null;
        this.length = null;
        this.content = null;
        this.element = null;
        this.characterFrequencyMap.clear();
        this.characterFrequencyMap = null;
        this.indexPath = null;
        this.multiValueIncludes.clear();
        this.multiValueIncludes = null;
        this.fetchIncludes.clear();
        this.fetchIncludes = null;
        this.fetchExcludes.clear();
        this.fetchExcludes = null;
        this.areaAnalyser = null;
        this.intValueFieldSet.clear();
        this.intValueFieldSet = null;
        this.longValueFieldSet.clear();
        this.longValueFieldSet = null;
        this.numberValueFieldSet.clear();
        this.numberValueFieldSet = null;
        this.trieNodeComparator = null;
        this.childrenNumComparator = null;
        this.keywordsContentComparator = null;
        this.featureALU = null;
    }
}
