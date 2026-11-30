package umastar.util;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** Tiện ích chuẩn hóa tập giá trị enum: bỏ phần tử null và luôn trả về {@link EnumSet} (thứ tự duyệt cố định theo khai báo enum). */
public final class EnumSets {

    private EnumSets() {
    }

    /** Sao chép thành EnumSet mới; đầu vào null hoặc rỗng cho ra tập rỗng. */
    public static <E extends Enum<E>> Set<E> copyOf(Collection<E> source, Class<E> type) {
        EnumSet<E> result = EnumSet.noneOf(type);
        if (source != null) {
            source.stream().filter(Objects::nonNull).forEach(result::add);
        }
        return result;
    }
}
