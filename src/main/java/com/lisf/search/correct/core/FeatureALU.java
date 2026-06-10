package com.lisf.search.correct.core;

import com.lisf.search.correct.util.CorrectConfig;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.pojo.POIScore;
import com.lisf.search.util.common.MathFunction;
import com.lisf.search.util.common.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * 特征运算器
 *
 * @author lisf
 */
public class FeatureALU {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(FeatureALU.class);

    /**
     * 特征运算器的实例
     */
    private static FeatureALU instance = new FeatureALU();

    /**
     * 获取特征运算器实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 特征数量
     */
    private int featureNum = 0;

    /**
     * 配置信息
     */
    private CorrectConfig config = null;

    /**
     * 数据的字符集编码
     */
    private String charset = null;

    /**
     * 各种特征的权重
     */
    private double[] weights = null;

    /**
     * 特征数据的内存模式，true表示全内存模式、false表示非全内存模式
     */
    private boolean mode = false;

    /**
     * 双数组Trie树的base数组
     */
    private int[] base = null;

    /**
     * 双数组Trie树的check数组
     */
    private int[] check = null;

    /**
     * 双数组Trie树编码与特征内容所在列表下标之间的索引
     */
    private long[] index = null;

    /**
     * POI所属行政区编码
     */
    private String[] adcode = null;

    /**
     * POI所有特征内容
     */
    private long[][] content = null;

    /**
     * POI所有特征的默认综合分值
     */
    private double[] score = null;

    /**
     * POI所有特征内容输入流，非全内存模式时有用
     */
    private FileInputStream reader = null;

    /**
     * 按行政区编码分区的特征统计数据
     */
    private FeatureStatData featureStatData = null;

    /**
     * 构造方法
     */
    private FeatureALU() {
        this(Integer.parseInt(CorrectConfig.getInstance().getConfig("config.feature.num", CorrectConstants.DEFAULT_CONFIG_FEATURE_NUM)));
    }

    /**
     * 构造方法
     *
     * @param featureNum 特征数量
     */
    private FeatureALU(int featureNum) {
        this.featureNum = featureNum;
        this.config = CorrectConfig.getInstance();
        this.charset = this.config.getConfig("system.data.charset", CorrectConstants.DEFAULT_DATA_CHARSET);
        this.featureStatData = FeatureStatData.getInstance(featureNum);
        this.mode = Boolean.parseBoolean(this.config.getConfig("config.feature.index.mode", CorrectConstants.DEFAULT_CONFIG_FEATURE_INDEX_MODE));
        this.initWeights(this.config.getConfig("config.feature.score.factor.weights", CorrectConstants.DEFAULT_CONFIG_FEATURE_SCORE_FACTOR_WEIGHTS));
        this.load(this.config.getConfig("config.feature.index.path", CorrectConstants.DEFAULT_CONFIG_FEATURE_INDEX_PATH));
    }

    /**
     * 初始化各种特征的权重。
     *
     * @param weights 权重配置信息
     */
    private void initWeights(String weights) {
        int i = 0;
        if (this.weights == null || this.weights.length < this.featureNum) {
            this.weights = new double[this.featureNum];
        }
        double sum = 0.00D;
        String[] features = CorrectConstants.SEMICOLON_REGEX.split(weights);
        while (this.featureNum > i) {
            double featureWeight = Double.parseDouble(features[i]);
            sum = sum + featureWeight;
            this.weights[i++] = featureWeight;
        }
        i = 0;
        while (this.featureNum > i) {
            this.weights[i] = this.weights[i++] / sum;
        }
    }

    /**
     * 加载特征索引。
     *
     * @param path 特征索引路径
     */
    private void load(String path) {
        StringBuilder indexPath = new StringBuilder(path);
        int baseLength = indexPath.length();
        try {
            FileInputStream in = new FileInputStream(indexPath.append(this.config.getConfig("config.feature.index.adcode.name", CorrectConstants.DEFAULT_CONFIG_FEATURE_INDEX_ADCODE_NAME)).toString());
            indexPath.delete(baseLength, indexPath.length());
            byte[] bytes = new byte[4];
            in.read(bytes);
            ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
            int size = byteBuffer.getInt();
            this.adcode = new String[size];
            int i = 0;
            while (size > i) {
                bytes = new byte[1];
                in.read(bytes);
                byteBuffer = ByteBuffer.wrap(bytes);
                bytes = new byte[byteBuffer.get()];
                in.read(bytes);
                this.adcode[i++] = new String(bytes, this.charset);
            }
            byteBuffer.clear();
            in.close();

            in = new FileInputStream(indexPath.append(this.config.getConfig("config.feature.index.score.name", CorrectConstants.DEFAULT_CONFIG_FEATURE_INDEX_SCORE_NAME)).toString());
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
            this.score = new double[size];
            while (i < size) {
                this.score[i++] = byteBuffer.getDouble();
            }
            byteBuffer.clear();

            in = new FileInputStream(indexPath.append(this.config.getConfig("config.feature.index.code.name", CorrectConstants.DEFAULT_CONFIG_FEATURE_INDEX_CODE_NAME)).toString());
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

            in = new FileInputStream(indexPath.append(this.config.getConfig("config.feature.index.index.name", CorrectConstants.DEFAULT_CONFIG_FEATURE_INDEX_INDEX_NAME)).toString());
            indexPath.delete(baseLength, indexPath.length());
            bytes = new byte[4];
            in.read(bytes);
            byteBuffer = ByteBuffer.wrap(bytes);
            size = byteBuffer.getInt();
            byteBuffer.clear();
            bytes = new byte[size * (this.mode ? 4 : 8)];
            in.read(bytes);
            in.close();
            byteBuffer = ByteBuffer.wrap(bytes);
            i = 0;
            this.index = new long[size];
            while (i < size) {
                this.index[i++] = this.mode ? byteBuffer.getInt() : byteBuffer.getLong();
            }
            byteBuffer.clear();
            byteBuffer = null;

            indexPath.append(this.config.getConfig("config.feature.index.content.name", CorrectConstants.DEFAULT_CONFIG_FEATURE_INDEX_CONTENT_NAME));
            if (this.mode) {
                in = new FileInputStream(indexPath.toString());
                bytes = new byte[4];
                in.read(bytes);
                byteBuffer = ByteBuffer.wrap(bytes);
                size = byteBuffer.getInt();
                byteBuffer.clear();
                bytes = new byte[size * 80];
                in.read(bytes);
                in.close();
                byteBuffer = ByteBuffer.wrap(bytes);
                i = 0;
                this.content = new long[size][this.featureNum];
                while (i < size) {
                    int j = 0;
                    while (this.featureNum > j) {
                        this.content[i][j++] = byteBuffer.getLong();
                    }
                    ++i;
                }
                byteBuffer.clear();
                byteBuffer = null;
            } else {
                this.reader = new FileInputStream(indexPath.toString());
            }
            indexPath.delete(0, indexPath.length());
            indexPath = null;
            in = null;
        } catch (IOException e) {
            FeatureALU.LOGGER.error(e.getMessage(), e);
        }
    }

    /**
     * 获取特征运算器实例。
     *
     * @param featureNum 特征数量
     * @return 特征运算器实例
     */
    public static FeatureALU getInstance(int featureNum) {
        if (FeatureALU.instance == null) {
            synchronized (FeatureALU.lock) {
                if (FeatureALU.instance == null) {
                    FeatureALU.instance = new FeatureALU(featureNum);
                }
            }
        }
        return FeatureALU.instance;
    }

    /**
     * 获取特征运算器实例。
     *
     * @return 特征运算器实例
     */
    public static FeatureALU getInstance() {
        if (FeatureALU.instance == null) {
            synchronized (FeatureALU.lock) {
                if (FeatureALU.instance == null) {
                    FeatureALU.instance = new FeatureALU();
                }
            }
        }
        return FeatureALU.instance;
    }

    /**
     * 计算给定id的指定特征位置的特征分值。
     *
     * @param i                特征所在特征列表的下标位置
     * @param sensitiveRatio   敏感区比例
     * @param factorDiscount   折扣
     * @param id               POI的ID
     * @param adcode           行政区编码
     * @param featureAccessory 特征附加信息
     * @return 特征分值
     */
    public double compute(int i, double sensitiveRatio, double factorDiscount, String id, String adcode, double[] featureAccessory) {
        int j = 0;
        double[] featureInfo = this.getFeatureInfo(i, id, adcode);
        double feature = featureInfo[j++];
        int k = 0;
        double min = featureInfo[j++];
        feature = (feature + featureAccessory[k++]) * featureAccessory[k];
        double score = Float.MIN_NORMAL;
        if (feature >= min && min != featureInfo[j]) {
            score = MathFunction.sigmoid(sensitiveRatio, min, featureInfo[j] * factorDiscount, feature);
        }
        return score;
    }

    /**
     * 计算给定id的所有特征分值的算数平均值。
     *
     * @param sensitiveRatio 敏感区比例
     * @param id             POI的ID
     * @param adcode         行政区编码
     * @return 所有特征分值的算数平均值
     */
    public double compute(double sensitiveRatio, String id, String adcode) {
        return MathFunction.arithmeticMean(this.computeScores(sensitiveRatio, id, adcode))[1];
    }

    /**
     * 计算给定id的所有特征分值的默认加权算术平均分值。
     *
     * @param sensitiveRatio 敏感区比例
     * @param id             POI的ID
     * @param adcode         行政区编码
     * @return 所有特征分值的默认加权算术平均分值
     */
    public double compute4Weight(double sensitiveRatio, String id, String adcode) {
        return this.compute(this.weights, sensitiveRatio, id, adcode);
    }

    /**
     * 计算给定id的所有特征分值的指定加权算术平均分值。
     *
     * @param weights        各种特征的权重
     * @param sensitiveRatio 敏感区比例
     * @param id             POI的ID
     * @param adcode         行政区编码
     * @return 所有特征分值的指定加权算术平均分值
     */
    public double compute(double[] weights, double sensitiveRatio, String id, String adcode) {
        int i = 0;
        double score = 0.00D;
        while (this.featureNum > i) {
            score = this.compute(i, sensitiveRatio, id, adcode) * weights[i++] + score;
        }
        return score;
    }

    /**
     * 计算给定id的所有特征分值的调和平均值。
     *
     * @param sensitiveRatio 敏感区比例
     * @param id             POI的ID
     * @param adcode         行政区编码
     * @return 所有特征分值的调和平均值
     */
    public double compute2HarmonicMean(double sensitiveRatio, String id, String adcode) {
        return MathFunction.harmonicMean(this.computeScores(sensitiveRatio, id, adcode));
    }

    /**
     * 计算给定id的所有特征分值的默认加权调和平均分值。
     *
     * @param sensitiveRatio 敏感区比例
     * @param id             POI的ID
     * @param adcode         行政区编码
     * @return 所有特征分值的默认加权调和平均分值
     */
    public double compute4Weight2HarmonicMean(double sensitiveRatio, String id, String adcode) {
        return this.compute2HarmonicMean(this.weights, sensitiveRatio, id, adcode);
    }

    /**
     * 计算给定id的所有特征分值的指定加权调和平均分值。
     *
     * @param weights        各种特征的权重
     * @param sensitiveRatio 敏感区比例
     * @param id             POI的ID
     * @param adcode         行政区编码
     * @return 所有特征分值的指定加权调和平均分值
     */
    public double compute2HarmonicMean(double[] weights, double sensitiveRatio, String id, String adcode) {
        return MathFunction.harmonicMean(weights, this.computeScores(sensitiveRatio, id, adcode));
    }

    /**
     * 计算给定id所有特征的分值。
     *
     * @param sensitiveRatio 敏感区比例
     * @param id             POI的ID
     * @param adcode         行政区编码
     * @return 当前id的所有特征分值
     */
    private double[] computeScores(double sensitiveRatio, String id, String adcode) {
        int i = 0;
        double[] scores = new double[this.featureNum];
        while (this.featureNum > i) {
            scores[i] = this.compute(i++, sensitiveRatio, id, adcode);
        }
        return scores;
    }

    /**
     * 计算给定id的指定特征位置的特征分值。
     *
     * @param i              特征所在特征列表的下标位置
     * @param sensitiveRatio 敏感区比例
     * @param id             POI的ID
     * @param adcode         行政区编码
     * @return 特征分值
     */
    public double compute(int i, double sensitiveRatio, String id, String adcode) {
        int j = 0;
        double[] featureInfo = this.getFeatureInfo(i, id, adcode);
        double feature = featureInfo[j++];
        double min = featureInfo[j++];
        double score = Float.MIN_NORMAL;
        if (feature >= min && min != featureInfo[j]) {
            score = MathFunction.sigmoid(sensitiveRatio, min, featureInfo[j], feature);
        }
        return score;
    }

    /**
     * 计算给定特征值的指定特征位置的特征分值。
     *
     * @param i              特征所在特征列表的下标位置
     * @param sensitiveRatio 敏感区比例
     * @param feature        特征值
     * @return 特征分值
     */
    public double compute(int i, double sensitiveRatio, double feature) {
        int j = 0;
        double[] factor = this.featureStatData.getFactor(i);
        double min = factor[j++];
        double score = Float.MIN_NORMAL;
        if (feature >= min && min != factor[j]) {
            score = MathFunction.sigmoid(sensitiveRatio, min, factor[j], feature);
        }
        return score;
    }

    /**
     * 计算给定特征值的默认特征位置（0）的特征分值。
     *
     * @param sensitiveRatio 敏感区比例
     * @param feature        特征值
     * @return 特征分值
     */
    public double compute(double sensitiveRatio, double feature) {
        return this.compute(0, sensitiveRatio, feature);
    }

    /**
     * 获取给定id的指定特征位置的特征信息。
     *
     * @param i      特征所在特征列表的下标位置
     * @param id     POI的ID
     * @param adcode 行政区编码
     * @return 特征信息：{ 特征值, 特征值定义域空间的最小值, 特征值定义域空间的最大值 }
     */
    public double[] getFeatureInfo(int i, String id, String adcode) {
        double feature = 0.00D;
        double min = Float.MIN_VALUE;
        double max = Float.MAX_VALUE;
        int idCode = this.encode(id);
        if (idCode >= 0) {
            long position = this.index[idCode];
            if (position >= 0) {
                if (this.mode) {
                    int j = 0;
                    int index = (int) position;
                    feature = this.content[index][i];
                    double[] factor = this.featureStatData.getFactor(!StringUtil.isEmpty(adcode) ? adcode : this.adcode[index], i);
                    min = factor[j++];
                    max = factor[j];
                } else {
                    int j = 0;
                    int index = (int) (position / 80L);
                    try {
                        this.reader.getChannel().position(i * 8 + position);
                        byte[] bytes = new byte[8];
                        this.reader.read(bytes);
                        feature = ByteBuffer.wrap(bytes).getLong();
                        bytes = null;
                    } catch (IOException e) {
                        FeatureALU.LOGGER.error(e.getMessage(), e);
                    }
                    double[] factor = this.featureStatData.getFactor(!StringUtil.isEmpty(adcode) ? adcode : this.adcode[index], i);
                    min = factor[j++];
                    max = factor[j];
                }
            }
        }
        return new double[]{feature, min, max};
    }

    /**
     * 获取给定id的默认特征位置（0）的特征信息。
     *
     * @param id     POI的ID
     * @param adcode 行政区编码
     * @return 特征信息：{ 特征值, 特征值定义域空间的最小值, 特征值定义域空间的最大值 }
     */
    public double[] getFeatureInfo(String id, String adcode) {
        return this.getFeatureInfo(0, id, adcode);
    }

    /**
     * 使用双数组Trie树对给定的id进行编码查找，编码查找失败返回-1。
     *
     * @param id POI的ID
     * @return 给定id的双数组Trie树编码
     */
    private int encode(String id) {
        if (!StringUtil.isEmpty(id)) {
            int i = 0;
            int lastC = id.charAt(i++);
            int lastBase = this.base[lastC];
            if (lastBase > Integer.MIN_VALUE) {
                int length = id.length();
                while (i < length) {
                    int currC = lastBase + id.charAt(i);
                    if (currC >= 0 && this.check[currC] == lastC) {
                        lastC = currC;
                        lastBase = this.base[lastC];
                        ++i;
                    } else {
                        break;
                    }
                }
                if (i < length) {
                    return -1;
                } else {
                    return lastC;
                }
            } else {
                return -1;
            }
        } else {
            return -1;
        }
    }

    /**
     * 获取指定id的所有特征的默认综合分值。
     *
     * @param id POI的ID
     * @return 当前id的所有特征的默认综合分值
     */
    public double getScore(String id) {
        double score = 0.00D;
        int idCode = this.encode(id);
        if (idCode >= 0) {
            long position = this.index[idCode];
            if (position >= 0) {
                if (this.mode) {
                    score = this.score[(int) position];
                } else {
                    score = this.score[(int) (position / 80L)];
                }
            }
        }
        return score;
    }

    /**
     * 获取指定id的所有特征的默认综合分值。
     *
     * @param id POI的ID
     * @return 当前id的所有特征的默认综合分值
     */
    public POIScore getScoreWithAdcode(String id) {
        double score = 0.00D;
        String adcode = null;
        int idCode = this.encode(id);
        if (idCode >= 0) {
            long position = this.index[idCode];
            if (position >= 0) {
                if (this.mode) {
                    score = this.score[(int) position];
                    adcode = this.adcode[(int) position];
                } else {
                    int index = (int) (position / 80L);
                    score = this.score[index];
                    adcode = this.adcode[index];
                }
            } else {
                return null;
            }
        }
        return new POIScore(score, adcode);
    }

    /**
     * 获取指定ID兴趣点所属行政区划的编码。
     *
     * @param id 指定兴趣点的ID
     * @return 指定ID兴趣点所属行政区划的编码
     */
    public String getAdcode(String id) {
        String adcode = null;
        int idCode = this.encode(id);
        if (idCode >= 0) {
            long position = this.index[idCode];
            if (position >= 0) {
                if (this.mode) {
                    adcode = this.adcode[(int) position];
                } else {
                    adcode = this.adcode[(int) (position / 80L)];
                }
            }
        }
        return adcode;
    }

    public static void main(String[] args) {
        int i = 0;
        String id = "emg:venue:3540000015";
        double[] featureAccessory = new double[]{0.00D, 1.00D};
        int featureNum = 10;
        FeatureALU featureALU = FeatureALU.getInstance(featureNum);
        while (i < featureNum) {
            double feature = featureALU.compute(i++, 0.90D, 1.00D, id, null, featureAccessory);
            System.out.println(feature);
        }
        System.out.println(featureALU.getScore(id));
    }

}