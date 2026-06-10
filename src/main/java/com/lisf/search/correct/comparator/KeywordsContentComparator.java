package com.lisf.search.correct.comparator;

import com.lisf.search.correct.pojo.KeywordsContentObject;

import java.util.Comparator;

/**
 * 知识库模型中关键词的升序比较器。
 *
 * @author lisf
 */
public class KeywordsContentComparator implements Comparator<KeywordsContentObject> {

    @Override
    public int compare(KeywordsContentObject o1, KeywordsContentObject o2) {
        String keywords1 = o1.getKeywords();
        String keywords2 = o2.getKeywords();
        int length1 = keywords1.length();
        int length2 = keywords2.length();
        for (int i = 0; i < length1 && i < length2; i++) {
            int c1 = keywords1.charAt(i);
            int c2 = keywords2.charAt(i);
            if (c1 != c2) {
                return c1 - c2;
            }
        }
        return length1 - length2;
    }

}
