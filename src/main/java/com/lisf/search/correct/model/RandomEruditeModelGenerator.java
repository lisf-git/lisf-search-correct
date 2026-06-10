package com.lisf.search.correct.model;

import com.lisf.search.aer.pojo.AreaLevel;
import com.lisf.search.correct.pojo.TopPOIContentObject;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.pojo.Fields;
import com.lisf.search.pojo.TopPOIType;
import com.lisf.search.qsp.QSPResult;
import com.lisf.search.qsp.QSPResultFlag;
import com.lisf.search.qsp.QSPResultToken;
import com.lisf.search.util.common.StringUtil;
import org.apache.lucene.document.Document;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.ScoreDoc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.Map.Entry;

/**
 * 随机知识库模型生成器。
 *
 * @author lisf
 *
 */
public class RandomEruditeModelGenerator extends AbstractEruditeModelGenerator {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(RandomEruditeModelGenerator.class);

    /**
     * 随机知识库模型生成器的实例
     */
    private static volatile RandomEruditeModelGenerator instance = null;

    /**
     * 获取随机知识库模型生成器实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 构造方法
     */
    private RandomEruditeModelGenerator() {
        super();
    }

    @SuppressWarnings("unchecked")
    @Override
    protected Map<String, TopPOIContentObject> generateKeywordsContentMap() throws Exception {
        int batchSize = Integer.parseInt(super.config.getConfig("config.erudite.src.batch.size", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SRC_BATCH_SIZE));
        BooleanQuery query = super.generateQuery(Fields.LAYER.getName(), super.config.getConfig("config.erudite.src.layer.standard.address", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SRC_LAYER_STANDARD_ADDRESS));
        IndexSearcher indexSearcher = super.generateIndexSearcher(StringUtil.STRING_EMPTY);
        int total = indexSearcher.count(query);
        int count = total / batchSize;
        if (total % batchSize != 0) {
            count = count + 1;
        }
        RandomEruditeModelGenerator.LOGGER.info(new StringBuilder("total: ").append(total).append(", batch_size: ").append(batchSize).append(", batch_num: ").append(count).append('.').toString());
        ScoreDoc[] scoreDocs = indexSearcher.search(query, count).scoreDocs;
        Map<String, TopPOIContentObject> keywordsContentMap = new HashMap<String, TopPOIContentObject>();

        int n = 0;
        int totalLimit = Integer.parseInt(super.config.getConfig("config.erudite.src.random.total.limit", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SRC_RANDOM_TOTAL_LIMIT));

        if (scoreDocs != null && scoreDocs.length > 0) {
            int i = 0;
            int j = 0;
            int length = scoreDocs.length;
            while (i < length) {
                Document doc = indexSearcher.storedFields().document(scoreDocs[i++].doc, super.fetchIncludes);
                String id = doc.get("id");
                doc.removeField("id");
                Map<String, Object> poi = super.doc2Map(doc);
                if (poi != null && poi.size() >= 1) {
                    String adcode = null;
                    Map<String, Object> parent = (Map<String, Object>) poi.get(Fields.PARENT.getName());
                    if (parent == null) {
                        adcode = super.defaultCountryAdcode;
                    } else {
                        adcode = (String) parent.get(Fields.CITY_ID.getName());
                        if (StringUtil.isEmpty(adcode)) {
                            adcode = (String) parent.get(Fields.PROVINCE_ID.getName());
                            if (StringUtil.isEmpty(adcode)) {
                                adcode = super.defaultCountryAdcode;
                            }
                        } else if (super.areaAnalyser.isMunicipalityOrSpecial(adcode) && super.areaAnalyser.getArea(adcode).getLevel() >= AreaLevel.CITY.getCode()) {
                            adcode = super.areaAnalyser.getAreaParents(adcode).get(0).getAdcode();
                        }
                    }
                    Iterator<Entry<String, TopPOIType>> keywordsMap = super.generateKeywordsMap(poi, adcode).entrySet().iterator();
                    if (keywordsMap.hasNext()) {
                        double score = super.featureALU.getScore(id);
                        super.collectKeywordsContent(id, adcode, score, keywordsMap.next(), keywordsContentMap);
                        while (keywordsMap.hasNext()) {
                            super.collectKeywordsContent(id, adcode, score, keywordsMap.next(), keywordsContentMap);
                        }
                        if (++n >= totalLimit) {
                            break;
                        }
                    }
                }
                if (i % batchSize == 0) {
                    RandomEruditeModelGenerator.LOGGER.info(new StringBuilder("total: ").append(total).append(", batch_size: ").append(batchSize).append(", batch_num: ").append(count).append(", curr_batch: ").append(j++).append('.').toString());
                }
            }
            if (i % batchSize != 0) {
                RandomEruditeModelGenerator.LOGGER.info(new StringBuilder("total: ").append(total).append(", batch_size: ").append(batchSize).append(", batch_num: ").append(count).append(", curr_batch: ").append(j).append('.').toString());
            }
        }
        return keywordsContentMap;
    }

    protected Set<String> generateAlias(String name, QSPResult qsp) {
        Set<String> alias = new HashSet<String>();
        QSPResultToken[] tokens = qsp.tokens;
        int tokenSize = tokens.length;
        Map<Integer, QSPResultToken> negligibleTokens = new HashMap<Integer, QSPResultToken>();
        int k = 0;
        int m = 0;
        while (m < tokenSize) {
            if ((tokens[m].flag >= QSPResultFlag.Nation && tokens[m].flag <= QSPResultFlag.District) || (tokens[m].flag >= QSPResultFlag.ProvinceShortName && tokens[m].flag <= QSPResultFlag.DistrictShortName)) {
                negligibleTokens.put(Integer.valueOf(k++), tokens[m]);
            } else if (tokens[m].flag != QSPResultFlag.Punctuation) {
                break;
            }
            ++m;
        }
        if (m < tokenSize && m >= 1 && k >= 1) {
            char[] text = qsp.text;
            StringBuilder template = new StringBuilder();
            template.append(text, tokens[m].offset, text.length - tokens[m].offset);
            int length = template.length();
            int num = 1 << k;
            for (int i = 0; i < num; i++) {
                String tag = StringUtil.numeric4LenStan(Integer.toBinaryString(i), k);
                for (int j = k - 1; j >= 0; j--) {
                    if (tag.charAt(j) == '1') {
                        QSPResultToken token = negligibleTokens.get(Integer.valueOf(j));
                        template.insert(0, text, token.offset, token.length);
                    }
                }
                String currName = template.toString();
                template.delete(0, template.length() - length);
                if (name.equals(currName)) {
                    continue;
                }
                alias.add(currName);
            }
        }
        return alias;
    }

    /**
     * 获取随机知识库模型生成器实例。
     *
     * @return 随机知识库模型生成器实例
     */
    public static RandomEruditeModelGenerator getInstance() {
        if (RandomEruditeModelGenerator.instance == null) {
            synchronized (RandomEruditeModelGenerator.lock) {
                if (RandomEruditeModelGenerator.instance == null) {
                    RandomEruditeModelGenerator.instance = new RandomEruditeModelGenerator();
                }
            }
        }
        return RandomEruditeModelGenerator.instance;
    }

    /**
     * 销毁整个随机知识库模型生成器对象
     */
    @Override
    public void destroy() {
        super.destroy();
        RandomEruditeModelGenerator.instance = null;
    }

    @Override
    protected boolean keywordsScopeIsCountry() {
        return true;
    }

    @Override
    protected String getName(Map<String, Object> poi) {
        return (String) poi.get("detail_search");
    }

    @Override
    protected int getChooseSynonymSizeLimit(int initChooseSynonymSizeLimit) {
        return initChooseSynonymSizeLimit / 2;
    }

    public static void main(String[] args) {
        long s = System.currentTimeMillis();
        RandomEruditeModelGenerator generator = RandomEruditeModelGenerator.getInstance();
        generator.write();
        System.out.println(System.currentTimeMillis() - s);
        generator.destroy();
        generator = null;
    }
}
