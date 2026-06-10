package com.lisf.search.correct.model;

import com.lisf.search.correct.pojo.TopPOIContentObject;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.pojo.Fields;
import com.lisf.search.pojo.TopPOIType;
import com.lisf.search.qsp.QSPResult;
import com.lisf.search.qsp.QSPResultFlag;
import com.lisf.search.qsp.QSPResultToken;
import com.lisf.search.util.common.StringUtil;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.TermQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.*;
import java.util.Map.Entry;

/**
 * 知识库模型生成器。
 *
 * @author lisf
 *
 */
public class EruditeModelGenerator extends AbstractEruditeModelGenerator {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(EruditeModelGenerator.class);

    /**
     * 知识库模型生成器的实例
     */
    private static volatile EruditeModelGenerator instance = null;

    /**
     * 获取知识库模型生成器实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 构造方法
     */
    private EruditeModelGenerator() {
        super();
    }

    @Override
    protected Map<String, TopPOIContentObject> generateKeywordsContentMap() throws Exception {
        Map<String, TopPOIContentObject> keywordsContentMap = new HashMap<String, TopPOIContentObject>();
        File file = new File(super.config.getConfig("config.erudite.seed.path", CorrectConstants.DEFAULT_CONFIG_ERUDITE_SEED_PATH));
        if (file.exists()) {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), super.charset));
            String line = in.readLine();
            while (line != null) {
                if (line.startsWith("#")) {
                    line = in.readLine();
                    continue;
                }
                String[] infos = CorrectConstants.EQUAL_REGEX.split(line, 0);
                if (infos.length <= 1) {
                    EruditeModelGenerator.LOGGER.error(line);
                    line = in.readLine();
                    continue;
                }
                String adcode = infos[1];
                Map<String, Object> poi = this.detail(infos[0], adcode);
                if (poi != null && poi.size() >= 1) {
                    Iterator<Entry<String, TopPOIType>> keywordsMap = super.generateKeywordsMap(poi, adcode).entrySet().iterator();
                    if (keywordsMap.hasNext()) {
                        double score = super.featureALU.getScore(infos[0]);
                        super.collectKeywordsContent(infos[0], infos[1], score, keywordsMap.next(), keywordsContentMap);
                        while (keywordsMap.hasNext()) {
                            super.collectKeywordsContent(infos[0], infos[1], score, keywordsMap.next(), keywordsContentMap);
                        }
                    }
                }
                line = in.readLine();
            }
            in.close();
            in = null;
        }
        return keywordsContentMap;
    }

    /**
     * 根据指定POI点的ID检索召回相应的POI点。
     *
     * @param id 指定的POI点ID
     * @return 召回的POI点
     */
    private Map<String, Object> detail(String id, String adcode) {
        try {
            IndexSearcher indexSearcher = super.generateIndexSearcher(adcode);
            Document doc = indexSearcher.storedFields().document(indexSearcher.search(new TermQuery(new Term("id", id)), 1).scoreDocs[0].doc, super.fetchIncludes);
            doc.removeField("id");
            Map<String, Object> poi = super.doc2Map(doc);
            if (poi != null) {
                return poi;
            }
        } catch (IOException e) {
            EruditeModelGenerator.LOGGER.error(e.getMessage(), e);
        }
        return null;
    }

    protected Set<String> generateAlias(String name, QSPResult qsp) {
        Set<String> alias = new HashSet<String>();
        QSPResultToken[] tokens = qsp.tokens;
        int tokenSize = tokens.length;
        Map<Integer, QSPResultToken> negligibleTokens = new HashMap<Integer, QSPResultToken>();
        int k = 0;
        int m = 0;
        while (m < tokenSize) {
            if ((tokens[m].flag >= QSPResultFlag.Nation && tokens[m].flag <= QSPResultFlag.DistrictShortName) || tokens[m].flag == QSPResultFlag.Brand) {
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
     * 获取知识库模型生成器实例。
     *
     * @return 知识库模型生成器实例
     */
    public static EruditeModelGenerator getInstance() {
        if (EruditeModelGenerator.instance == null) {
            synchronized (EruditeModelGenerator.lock) {
                if (EruditeModelGenerator.instance == null) {
                    EruditeModelGenerator.instance = new EruditeModelGenerator();
                }
            }
        }
        return EruditeModelGenerator.instance;
    }

    /**
     * 销毁整个知识库模型生成器对象
     */
    @Override
    public void destroy() {
        super.destroy();
        EruditeModelGenerator.instance = null;
    }

    @Override
    protected boolean keywordsScopeIsCountry() {
        return false;
    }

    @SuppressWarnings("unchecked")
    @Override
    protected String getName(Map<String, Object> poi) {
        Map<String, String> nameMap = (Map<String, String>) poi.get(Fields.NAME.getName());
        if (nameMap != null && nameMap.size() >= 1) {
            return StringUtil.toSingleByteCharacter(StringUtil.toSimplifiedChinese(nameMap.get(Fields.DEFAULT.getName()).toLowerCase()));
        }
        return null;
    }

    @Override
    protected int getChooseSynonymSizeLimit(int initChooseSynonymSizeLimit) {
        return initChooseSynonymSizeLimit;
    }

    public static void main(String[] args) {
        long s = System.currentTimeMillis();
        EruditeModelGenerator generator = EruditeModelGenerator.getInstance();
        generator.write();
        System.out.println(System.currentTimeMillis() - s);
        generator.destroy();
        generator = null;
    }
}
