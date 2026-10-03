package it.csa.sinergia.engine.infrastructure.mapper;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public class MapperUtility {

    /**
     * Converte ricorsivamente una List<S> in una List<T>.
     *
     * @param source lista d’ingresso
     * @param mapper funzione che converte un singolo elemento S → T
     * @return lista convertita
     */
    public static <S, T> List<T> mapChildren(
            List<S> source,
            Function<S, T> mapper) {

        return source.stream()
                .map(mapper)
                .collect(Collectors.toList());
    }
}
