package com.lisf.search.correct.util;

import com.lisf.search.util.comparator.StringComparator;
import com.lisf.search.util.comparator.StringLengthComparator;

import java.util.regex.Pattern;

/**
 * 常量信息
 *
 * @author lisf
 */
public interface CorrectConstants {

    /**
     * 配置文件路径
     */
    String CONFIG_PATH = "correct-config.properties";

    /**
     * 默认数据字符集编码
     */
    String DEFAULT_DATA_CHARSET = "UTF-8";

    /**
     * 默认特征统计数据目录路径
     */
    String DEFAULT_CONFIG_FEATURE_STAT_PATH = "/zhaoqieziindex/sort/feature/stat/";

    /**
     * 默认特征统计数据的统计因子数
     */
    String DEFAULT_CONFIG_FEATURE_STAT_FACTOR_NUM = "8";

    /**
     * 默认最大众数频率的分界点
     */
    String DEFAULT_CONFIG_FEATURE_STAT_MODE_MAX_FRE_INFLECTION_POINT = "8192";

    /**
     * 默认特征统计数据的文件后缀名
     */
    String DEFAULT_CONFIG_FEATURE_STAT_FILE_EXT = ".sta";

    /**
     * 默认特征数据索引目录路径
     */
    String DEFAULT_CONFIG_FEATURE_INDEX_PATH = "/zhaoqieziindex/major_searcher/data/heat/";

    /**
     * 默认特征数据的内存模式，true表示全内存模式、false表示非全内存模式
     */
    String DEFAULT_CONFIG_FEATURE_INDEX_MODE = "true";

    /**
     * 默认特征数据索引中存储行政区划编码数据的文件后缀名
     */
    String DEFAULT_CONFIG_FEATURE_INDEX_ADCODE_NAME = "adcode";

    /**
     * 默认特征数据索引中存储索引编码数据的文件后缀名
     */
    String DEFAULT_CONFIG_FEATURE_INDEX_CODE_NAME = "code";

    /**
     * 默认特征数据索引中存储索引位置数据的文件后缀名
     */
    String DEFAULT_CONFIG_FEATURE_INDEX_INDEX_NAME = "index";

    /**
     * 默认特征数据索引中存储内容数据的文件后缀名
     */
    String DEFAULT_CONFIG_FEATURE_INDEX_CONTENT_NAME = "content";

    /**
     * 默认特征数据索引中存储综合分值数据的文件后缀名
     */
    String DEFAULT_CONFIG_FEATURE_INDEX_SCORE_NAME = "score";

    /**
     * 默认特征数量
     */
    String DEFAULT_CONFIG_FEATURE_NUM = "10";

    /**
     * 默认所有特征在综合分值中的权重
     */
    String DEFAULT_CONFIG_FEATURE_SCORE_FACTOR_WEIGHTS = "6.00;7.00;5.00;6.00;4.00;5.00;3.00;4.00;2.00;3.00";

    /**
     * 默认知识库数据来源索引目录路径
     */
    String DEFAULT_CONFIG_ERUDITE_SRC_INDEX_PATH = "/zhaoqieziindex/warehouse";

    /**
     * 默认知识库数据来源获取批量大小
     */
    String DEFAULT_CONFIG_ERUDITE_SRC_BATCH_SIZE = "500";

    /**
     * 默认知识库数据来源随机获取的数据总量大小
     */
    String DEFAULT_CONFIG_ERUDITE_SRC_RANDOM_TOTAL_LIMIT = "2000000";

    /**
     * 默认知识库数据来源索引中多值字段名称列表，多个字段名称之间用逗号分隔
     */
    String DEFAULT_CONFIG_ERUDITE_SRC_MULTI_VALUE_INCLUDES = "address_parts.street.default_,address_parts.street.en_,category.name.default_,category.name.en_,brand.name.default_,brand.name.en_,brand.alias.default_,brand.alias.en_,alias,alias_en";

    /**
     * 默认需要从知识库数据来源索引中获取值的字段名称列表，多个字段名称之间用逗号分隔
     */
    String DEFAULT_CONFIG_ERUDITE_SRC_FETCH_INCLUDES = "id,parent.country.default_,parent.country.en_,parent.country_id,parent.province.default_,parent.province.en_,parent.province_id,parent.city.default_,parent.city.en_,parent.city_id,parent.county.default_,parent.county.en_,parent.county_id,source,priority,layer,center_point.lon,center_point.lat,popularity,name.default_,name.en_,source_id,category.name.default_,category.name.en_,category.featcode,brand.name.default_,brand.name.en_,brand.alias.default_,brand.alias.en_,alias";

    /**
     * 默认不需要从知识库数据来源索引中获取值的字段名称列表，多个字段名称之间用逗号分隔
     */
    String DEFAULT_CONFIG_ERUDITE_SRC_FETCH_EXCLUDES = "bounding_box,shape,address_parts,alias,alias_search,route_point,detail_search,en_flag,primary_score";

    /**
     * 默认知识库数据来源索引中标注地址数据层的数据筛选条件值，多个条件值之间用逗号分隔
     */
    String DEFAULT_CONFIG_ERUDITE_SRC_LAYER_STANDARD_ADDRESS = "standard";

    /**
     * 默认知识库数据种子文件路径
     */
    String DEFAULT_CONFIG_ERUDITE_SEED_PATH = "/zhaoqieziindex/sort/feature/orig/feature.txt";

    /**
     * 默认知识库模型重点关注关键词数据文件路径
     */
    String DEFAULT_CONFIG_ERUDITE_ATTENTIONS_PATH = "/zhaoqieziindex/erudite/attentions.txt";

    /**
     * 默认调试模式下持久化知识库模型中使用关键词构建模型过程的调试数据文件路径
     */
    String DEFAULT_CONFIG_ERUDITE_DEBUG_PATH = "/zhaoqieziindex/erudite/debug.txt";

    /**
     * 默认调试模式下持久化构建知识库模型的关键词数据文件路径
     */
    String DEFAULT_CONFIG_ERUDITE_PERSISTENCE_PATH = "/zhaoqieziindex/erudite/persistence.txt";

    /**
     * 默认知识库模型目录路径
     */
    String DEFAULT_CONFIG_ERUDITE_MODEL_PATH = "/zhaoqieziindex/erudite/model/";

    /**
     * 默认知识库模型的内存模式，true表示全内存模式、false表示非全内存模式
     */
    String DEFAULT_CONFIG_ERUDITE_MODEL_MODE = "true";

    /**
     * 默认知识库模型中存储字符统计数据的文件后缀名
     */
    String DEFAULT_CONFIG_ERUDITE_MODEL_CHARACTER_NAME = "character";

    /**
     * 默认知识库模型中存储关键词编码数据的文件后缀名
     */
    String DEFAULT_CONFIG_ERUDITE_MODEL_ELEMENT_NAME = "element";

    /**
     * 默认知识库模型中存储内容数据的文件后缀名
     */
    String DEFAULT_CONFIG_ERUDITE_MODEL_CONTENT_NAME = "content";

    /**
     * 默认知识库模型中存储范围数据的文件后缀名
     */
    String DEFAULT_CONFIG_ERUDITE_MODEL_RANGE_NAME = "range";

    /**
     * 默认知识库模型中存储模型编码数据的文件后缀名
     */
    String DEFAULT_CONFIG_ERUDITE_MODEL_CODE_NAME = "code";

    /**
     * 默认知识库模型中拼音转换数据文件路径
     */
    String DEFAULT_CONFIG_ERUDITE_SPELL_PATH = "spell.txt";

    /**
     * 默认知识库模型重点关注关键词数据是否需要排序，true为需要、false为不需要
     */
    String DEFAULT_CONFIG_ERUDITE_ATTENTIONS_NEED_SORT = "true";

    /**
     * 默认知识库模型是否开启调试模式，true为开启、false关闭
     */
    String DEFAULT_CONFIG_ERUDITE_DEBUG_ENABLE = "true";

    /**
     * 默认知识库模型选取同义词数量大小的最大限度
     */
    String DEFAULT_CONFIG_ERUDITE_SYNONYM_SIZE_CHOOSE_LIMIT = "16";

    /**
     * 默认知识库模型生成同义词数量大小的最大限度
     */
    String DEFAULT_CONFIG_ERUDITE_SYNONYM_SIZE_GENERATE_LIMIT = "1024";

    /**
     * 默认知识库模型选取范围节点的数量限制
     */
    String DEFAULT_CONFIG_ERUDITE_RANGE_NODE_NUM_CHOOSE_LIMIT = "4";

    /**
     * 默认知识库模型召回范围节点的数量限制
     */
    String DEFAULT_CONFIG_ERUDITE_RANGE_NODE_NUM_RECALL_LIMIT = "2147483647";

    /**
     * 默认知识库模型选取头条兴趣点的数量
     */
    String DEFAULT_CONFIG_ERUDITE_TOP_SIZE_CHOOSE_LIMIT = "512";

    /**
     * 默认知识库模型召回头条兴趣点的数量
     */
    String DEFAULT_CONFIG_ERUDITE_TOP_SIZE_RECALL_LIMIT = "4096";

    /**
     * 默认知识库模型输入选取头条兴趣点数量参数是否生效可用，true为生效可用、false为失效不可用
     */
    String DEFAULT_CONFIG_IN_SIZE_ENABLE = "false";

    /**
     * 默认在不限定在特定行政区划编码内的情况下，知识库模型召回的头条兴趣点所属行政区划编码与规定的行政区划编码不匹配时综合分值的折扣
     */
    String DEFAULT_CONFIG_UNMATCH_ADCODE_SCORE_DISCOUNT = "0.50";

    /**
     * 默认纠错数据目录路径
     */
    String DEFAULT_CONFIG_CORRECT_PATH = "/zhaoqieziindex/correct/";

    /**
     * 默认纠错时知识库模型是否开启限定在特定行政区划编码内，true为开启、false为关闭
     */
    String DEFAULT_CONFIG_CORRECT_ERUDITE_ADCODE_LIMIT = "false";

    /**
     * 默认纠错时知识库模型选取头条兴趣点的数量
     */
    String DEFAULT_CONFIG_CORRECT_ERUDITE_SIZE = "10";

    /**
     * 默认纠错结果的最大数量
     */
    String DEFAULT_CONFIG_CORRECT_NUM_MAX = "2";

    /**
     * 默认纠错中文字符编辑距离限制
     */
    String DEFAULT_CONFIG_CORRECT_CHINESE_LEVENSHTEIN_LIMIT = "1";

    /**
     * 默认纠错中文分词编辑距离限制
     */
    String DEFAULT_CONFIG_CORRECT_CHINESE_SEG_LEVENSHTEIN_LIMIT = "1";

    /**
     * 默认纠错过滤中文分词编辑距离限制
     */
    String DEFAULT_CONFIG_CORRECT_CHINESE_FILTER_SEG_LEVENSHTEIN_LIMIT = "1";

    /**
     * 默认纠错中文拼音相同时额外加分值
     */
    String DEFAULT_CONFIG_CORRECT_CHINESE_SCORE_EXTRA_SAME_SPELL = "0.30";

    /**
     * 默认纠错是中文形近字时额外加分值
     */
    String DEFAULT_CONFIG_CORRECT_CHINESE_SCORE_EXTRA_SIMILAR = "0.20";

    /**
     * 默认纠错中文简拼相同时额外加分值
     */
    String DEFAULT_CONFIG_CORRECT_CHINESE_SCORE_EXTRA_SAME_ICOACS = "0.10";

    /**
     * 默认纠错中文最小分值
     */
    String DEFAULT_CONFIG_CORRECT_CHINESE_SCORE_MIN = "0.50";

    /**
     * 默认纠错其它最小分值
     */
    String DEFAULT_CONFIG_CORRECT_OTHER_SCORE_MIN = "0.30";

    /**
     * 默认纠错与满分的误差范围
     */
    String DEFAULT_CONFIG_CORRECT_SUPER_SCORE_ERROR = "0.000001";

    /**
     * 默认行政区划编码
     */
    String DEFAULT_CONFIG_DEFAULT_ADCODE = "110000";

    /**
     * 空格正则表达式
     */
    Pattern SPACE_REGEX = Pattern.compile("\\s+", Pattern.MULTILINE);

    /**
     * 等号正则表达式
     */
    Pattern EQUAL_REGEX = Pattern.compile("\\s*=+\\s*", Pattern.MULTILINE);

    /**
     * 分号正则表达式
     */
    Pattern SEMICOLON_REGEX = Pattern.compile("\\s*;+\\s*", Pattern.MULTILINE);

    /**
     * 逗号正则表达式
     */
    Pattern COMMA_REGEX = Pattern.compile("\\s*,+\\s*", Pattern.MULTILINE);

    /**
     * 点正则表达式
     */
    Pattern DOT_REGEX = Pattern.compile("\\s*\\.+\\s*", Pattern.MULTILINE);

    /**
     * 斜线号正则表达式
     */
    Pattern SLASH_REGEX = Pattern.compile("\\s*/+\\s*", Pattern.MULTILINE);

    /**
     * 以空格开始正则表达式
     */
    Pattern START_SPACE_REGEX = Pattern.compile("^\\s+", Pattern.MULTILINE);

    /**
     * 以空格结束正则表达式
     */
    Pattern END_SPACE_REGEX = Pattern.compile("\\s+$", Pattern.MULTILINE);

    /**
     * 连续两个及以上空格正则表达式
     */
    Pattern MULTI_SPACE_REGEX = Pattern.compile("\\s{2,}", Pattern.MULTILINE);

    /**
     * 标点符号正则表达式
     */
    Pattern PUNCTUATION_REGEX = Pattern.compile("(?:\\p{P}|[\\s\\+\\$\\^<>=×￥~～`\\|])+", Pattern.MULTILINE);

    /**
     * 特殊大学校区正则表达式
     */
    Pattern SPECIAL_UNIVERSITY_CAMPUS_REGEX = Pattern.compile(".+?大学?((?:东[南北]?|南|西[南北]?|北|中)校?区)", Pattern.MULTILINE);

    /**
     * 乡镇正则表达式
     */
    Pattern TOWN_REGEX = Pattern.compile("(.{2,}?)([镇乡]?[镇乡])", Pattern.MULTILINE);

    /**
     * 一维空字符数组
     */
    char[] ONE_DIMENSIONAL_CHAR_ARRAY_EMPTY = new char[0];

    /**
     * 二维空字符数组
     */
    char[][] TOW_DIMENSIONAL_CHAR_ARRAY_EMPTY = new char[0][0];

    /**
     * 字符串升序比较器
     */
    StringComparator STRING_COMPARATOR = new StringComparator();

    /**
     * 字符串长度降序比较器
     */
    StringLengthComparator STRING_LENGTH_COMPARATOR = new StringLengthComparator();
}
