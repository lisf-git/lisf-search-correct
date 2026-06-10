package com.lisf.search.correct.core;

import com.lisf.search.correct.util.CorrectConfig;
import com.lisf.search.correct.util.CorrectConstants;
import com.lisf.search.util.common.FileUtil;
import com.lisf.search.util.common.MathFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

/**
 * 特征统计数据。
 *
 * @author lisf
 */
public class FeatureStatData {

    /**
     * 日志对象
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(FeatureStatData.class);

    /**
     * 特征统计数据实例
     */
    private static FeatureStatData instance = new FeatureStatData();

    /**
     * 获取特征统计数据实例的锁
     */
    private static byte[] lock = new byte[0];

    /**
     * 配置信息
     */
    private CorrectConfig config = null;

    /**
     * 特征数量
     */
    private int featureNum = 0;

    /**
     * 特征统计数据的统计因子数
     */
    private int statFactorNum = 0;

    /**
     * 最大众数频率的分界点
     */
    private int modeMaxFreInflectionPoint = 0;

    /**
     * 特征统计数据的文件后缀名
     */
    private String statFileExt = null;

    /**
     * 默认行政区划的编码
     */
    private String defaultAdcode = null;

    /**
     * 按行政区划编码进行分组的特征统计数据
     */
    private Map<String, double[][]> statMap = null;

    /**
     * 按行政区划编码进行分组的特征缩放因子数据
     */
    private Map<String, double[][]> factorMap = null;

    /**
     * 构造方法
     */
    private FeatureStatData() {
        this(Integer.parseInt(CorrectConfig.getInstance().getConfig("config.feature.num", CorrectConstants.DEFAULT_CONFIG_FEATURE_NUM)));
    }

    /**
     * 构造方法
     *
     * @param featureNum 特征数量
     */
    private FeatureStatData(int featureNum) {
        this.config = CorrectConfig.getInstance();
        this.featureNum = featureNum;
        this.statFactorNum = Integer.parseInt(this.config.getConfig("config.feature.stat.factor.num", CorrectConstants.DEFAULT_CONFIG_FEATURE_STAT_FACTOR_NUM));
        this.modeMaxFreInflectionPoint = Integer.parseInt(this.config.getConfig("config.feature.stat.mode.max.fre.inflection.point", CorrectConstants.DEFAULT_CONFIG_FEATURE_STAT_MODE_MAX_FRE_INFLECTION_POINT));
        this.statFileExt = this.config.getConfig("config.feature.stat.file.ext", CorrectConstants.DEFAULT_CONFIG_FEATURE_STAT_FILE_EXT);
        this.defaultAdcode = this.config.getConfig("config.default.adcode", CorrectConstants.DEFAULT_CONFIG_DEFAULT_ADCODE);
        this.statMap = new HashMap<String, double[][]>();
        this.factorMap = new HashMap<String, double[][]>();
        this.load(this.config.getConfig("config.feature.stat.path", CorrectConstants.DEFAULT_CONFIG_FEATURE_STAT_PATH), this.config.getConfig("system.data.charset", CorrectConstants.DEFAULT_DATA_CHARSET));
    }

    /**
     * 加载特征统计数据。
     *
     * @param path    全部特征统计数据文件所在父目录的路径
     * @param charset 字符集编码
     */
    private void load(String path, String charset) {
        int i = 0;
        File[] files = new File(path).listFiles(FileUtil.getEndsWithFilter(this.statFileExt));
        int size = files.length;
        while (i < size) {
            int j = 0;
            File file = files[i++];
            double[][] stat = new double[this.featureNum][this.statFactorNum];
            double[][] factor = new double[this.featureNum][2];
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), charset));
                String line = in.readLine();
                while (j < this.featureNum && line != null) {
                    int k = 1;
                    int m = 0;
                    String[] infos = CorrectConstants.SPACE_REGEX.split(line, 0);
                    int length = infos.length;
                    while (m < this.statFactorNum && k < length) {
                        stat[j][m++] = Double.parseDouble(infos[k++]);
                    }
                    m = 0;
                    double min = stat[j][m++];
                    double max = stat[j][m++];
					/* double avg = stat[j][m++];
					double median = stat[j][++m];
					m = 0;
					if (avg > median) {
						factor[j][m++] = min;
						factor[j++][m] = Math.min((avg * 2.00D) - min, max);
					} else {
						factor[j][m++] = Math.max((median * 2.00D) - max, min);
						factor[j++][m] = max;
					} */
                    double avg = stat[j][m++];
                    double avg4Unique = stat[j][m++];
                    double median = stat[j][m++];
                    double median4Unique = stat[j][m++];
                    double modeMax = stat[j][m++];
                    double modeMax4Fre = stat[j][m];
                    m = 0;
                    if (modeMax4Fre >= this.modeMaxFreInflectionPoint) {
                        if (min == modeMax) {
                            factor[j][m++] = min;
                            factor[j++][m] = Math.max(Math.min(avg, median), Math.min(avg4Unique, median4Unique));
                        } else if (modeMax > min) {
                            double middle = avg;
                            if (middle < median) {
                                middle = median;
                            }
                            double difference = Math.min(middle - min, max - middle);
                            double finalMin = Math.max(middle - difference, modeMax);
                            double finalMax = Math.min(middle + difference, max);
                            if (finalMin >= finalMax) {
                                finalMin = min;
                                finalMax = max;
                            }
                            factor[j][m++] = finalMin;
                            factor[j++][m] = finalMax;
                        } else {
                            double middle = MathFunction.arithmeticMean(new double[]{avg, avg4Unique, median, median4Unique, modeMax})[1];
                            double difference = Math.min(middle - min, max - middle);
                            double finalMin = Math.max(middle - difference, min);
                            double finalMax = Math.min(middle + difference, max);
                            if (finalMin >= finalMax) {
                                finalMin = min;
                                finalMax = max;
                            }
                            factor[j][m++] = finalMin;
                            factor[j++][m] = finalMax;
                        }
                    } else if (modeMax > median || modeMax > median4Unique) {
                        double middle = modeMax;
                        if (middle <= median) {
                            middle = median;
                        } else if (middle < median4Unique) {
                            middle = median4Unique;
                        }
                        double difference = Math.min(middle - min, max - middle);
                        double finalMin = Math.max(middle - difference, min);
                        double finalMax = Math.min(middle + difference, max);
                        if (finalMin >= finalMax) {
                            finalMin = min;
                            finalMax = max;
                        }
                        factor[j][m++] = finalMin;
                        factor[j++][m] = finalMax;
                    } else if (modeMax > min) {
                        double middle = MathFunction.arithmeticMean(new double[]{avg, avg4Unique, median, median4Unique})[1];
                        double difference = Math.min(middle - min, max - middle);
                        double finalMin = Math.max(middle - difference, min);
                        double finalMax = Math.min(middle + difference, max);
                        if (finalMin >= finalMax) {
                            finalMin = min;
                            finalMax = max;
                        }
                        factor[j][m++] = finalMin;
                        factor[j++][m] = finalMax;
                    } else {
                        factor[j][m++] = min;
                        factor[j++][m] = max;
                    }
                    line = in.readLine();
                }
                in.close();
                in = null;
            } catch (NumberFormatException e) {
                FeatureStatData.LOGGER.error(e.getMessage(), e);
            } catch (UnsupportedEncodingException e) {
                FeatureStatData.LOGGER.error(e.getMessage(), e);
            } catch (FileNotFoundException e) {
                FeatureStatData.LOGGER.error(e.getMessage(), e);
            } catch (IOException e) {
                FeatureStatData.LOGGER.error(e.getMessage(), e);
            }
            String adcode = file.getName();
            int index = adcode.lastIndexOf(".");
            if (index != -1) {
                adcode = adcode.substring(0, index);
            }
            this.statMap.put(adcode, stat);
            this.factorMap.put(adcode, factor);
        }
    }

    /**
     * 获取特征统计数据实例
     *
     * @return 特征统计数据实例
     */
    public static FeatureStatData getInstance() {
        if (FeatureStatData.instance == null) {
            synchronized (FeatureStatData.lock) {
                if (FeatureStatData.instance == null) {
                    FeatureStatData.instance = new FeatureStatData();
                }
            }
        }
        return FeatureStatData.instance;
    }

    /**
     * 获取特征统计数据实例
     *
     * @return 特征统计数据实例
     */
    public static FeatureStatData getInstance(int featureNum) {
        if (FeatureStatData.instance == null) {
            synchronized (FeatureStatData.lock) {
                if (FeatureStatData.instance == null) {
                    FeatureStatData.instance = new FeatureStatData(featureNum);
                }
            }
        }
        return FeatureStatData.instance;
    }

    /**
     * 获取按行政区划编码进行分组的特征统计数据。
     *
     * @return 按行政区划编码进行分组的特征统计数据
     */
    public Map<String, double[][]> getStatMap() {
        return statMap;
    }

    /**
     * 获取给定行政区划编码下的全部特征统计数据。
     *
     * @param adcode 给定行政区划编码
     * @return 给定行政区划编码下的全部特征统计数据
     */
    public double[][] getStat(String adcode) {
        double[][] stat = this.statMap.get(adcode);
        if (stat == null) {
            return this.statMap.get(this.defaultAdcode);
        }
        return stat;
    }

    /**
     * 获取给定行政区划编码下指定特征的统计数据。
     *
     * @param adcode  给定行政区划编码
     * @param feature 指定特征索引位置
     * @return 给定行政区划编码下指定特征的统计数据
     */
    public double[] getStat(String adcode, int feature) {
        double[][] stat = this.statMap.get(adcode);
        if (stat == null) {
            return this.statMap.get(this.defaultAdcode)[feature];
        }
        return stat[feature];
    }

    /**
     * 获取给定行政区划编码下指定特征的特定统计因子数据。
     *
     * @param adcode  给定行政区划编码
     * @param feature 指定特征索引位置
     * @param factor  特定统计因子索引位置
     * @return 给定行政区划编码下指定特征的特定统计因子数据
     */
    public double getStat(String adcode, int feature, int factor) {
        double[][] stat = this.statMap.get(adcode);
        if (stat == null) {
            return this.statMap.get(this.defaultAdcode)[feature][factor];
        }
        return stat[feature][factor];
    }

    /**
     * 获取默认行政区划编码下的全部特征统计数据。
     *
     * @return 默认行政区划编码下的全部特征统计数据
     */
    public double[][] getStat() {
        return this.statMap.get(this.defaultAdcode);
    }

    /**
     * 获取默认行政区划编码下指定特征的统计数据。
     *
     * @param feature 指定特征索引位置
     * @return 默认行政区划编码下指定特征的统计数据
     */
    public double[] getStat(int feature) {
        return this.statMap.get(this.defaultAdcode)[feature];
    }

    /**
     * 获取默认行政区划编码下指定特征的特定统计因子数据。
     *
     * @param feature 指定特征索引位置
     * @param factor  特定统计因子索引位置
     * @return 默认行政区划编码下指定特征的特定统计因子数据
     */
    public double getStat(int feature, int factor) {
        return this.statMap.get(this.defaultAdcode)[feature][factor];
    }

    /**
     * 获取按行政区划编码进行分组的特征缩放因子数据。
     *
     * @return 按行政区划编码进行分组的特征缩放因子数据
     */
    public Map<String, double[][]> getFactorMap() {
        return factorMap;
    }

    /**
     * 获取给定行政区划编码下的全部特征缩放因子数据。
     *
     * @param adcode 给定行政区划编码
     * @return 给定行政区划编码下的全部特征缩放因子数据
     */
    public double[][] getFactor(String adcode) {
        double[][] factors = this.factorMap.get(adcode);
        if (factors == null) {
            return this.factorMap.get(this.defaultAdcode);
        }
        return factors;
    }

    /**
     * 获取给定行政区划编码下指定特征的缩放因子数据。
     *
     * @param adcode  给定行政区划编码
     * @param feature 指定特征索引位置
     * @return 给定行政区划编码下指定特征的缩放因子数据
     */
    public double[] getFactor(String adcode, int feature) {
        double[][] factors = this.factorMap.get(adcode);
        if (factors == null) {
            return this.factorMap.get(this.defaultAdcode)[feature];
        }
        return factors[feature];
    }

    /**
     * 获取给定行政区划编码下指定特征的特定缩放因子数据。
     *
     * @param adcode  给定行政区划编码
     * @param feature 指定特征索引位置
     * @param factor  特定缩放因子索引位置
     * @return 给定行政区划编码下指定特征的特定缩放因子数据
     */
    public double getFactor(String adcode, int feature, int factor) {
        double[][] factors = this.factorMap.get(adcode);
        if (factors == null) {
            return this.factorMap.get(this.defaultAdcode)[feature][factor];
        }
        return factors[feature][factor];
    }

    /**
     * 获取默认行政区划编码下的全部特征缩放因子数据。
     *
     * @return 默认行政区划编码下的全部特征缩放因子数据
     */
    public double[][] getFactor() {
        return this.factorMap.get(this.defaultAdcode);
    }

    /**
     * 获取默认行政区划编码下指定特征的缩放因子数据。
     *
     * @param feature 指定特征索引位置
     * @return 默认行政区划编码下指定特征的缩放因子数据
     */
    public double[] getFactor(int feature) {
        return this.factorMap.get(this.defaultAdcode)[feature];
    }

    /**
     * 获取默认行政区划编码下指定特征的特定缩放因子数据。
     *
     * @param feature 指定特征索引位置
     * @param factor  特定缩放因子索引位置
     * @return 默认行政区划编码下指定特征的特定缩放因子数据
     */
    public double getFactor(int feature, int factor) {
        return this.factorMap.get(this.defaultAdcode)[feature][factor];
    }

}
