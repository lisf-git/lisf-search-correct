package com.lisf.search.correct.comparator;

import com.lisf.search.correct.pojo.ChineseSpellObject;

import java.util.Comparator;

/**
 * 汉字在知识库模型中出现次数的降序比较器。
 *
 * @author lisf
 */
public class ChineseSpellComparator implements Comparator<ChineseSpellObject> {

    @Override
    public int compare(ChineseSpellObject o1, ChineseSpellObject o2) {
        return o2.getFrequency() - o1.getFrequency();
    }

}
