package com.lisf.search.correct.comparator;

import com.lisf.search.correct.pojo.RangeObject;

import java.util.Comparator;

/**
 * 匹配知识库模型召回长度的降序比较器。
 *
 * @author lisf
 */
public class RangeLengthComparator implements Comparator<RangeObject> {

    @Override
    public int compare(RangeObject o1, RangeObject o2) {
        return o2.getLength() - o1.getLength();
    }

}
