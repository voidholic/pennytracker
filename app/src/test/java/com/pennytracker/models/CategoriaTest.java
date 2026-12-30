package com.pennytracker.models;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CategoriaTest {

    @Test
    public void indexOfId_findsTheCategoryByIdAndNotByPosition() {
        List<Categoria> categorias = Arrays.asList(categoria(7), categoria(3), categoria(12));

        assertEquals(0, Categoria.indexOfId(categorias, 7));
        assertEquals(2, Categoria.indexOfId(categorias, 12));
    }

    @Test
    public void indexOfId_returnsMinusOneWhenMissing() {
        assertEquals(-1, Categoria.indexOfId(Collections.singletonList(categoria(7)), 1));
        assertEquals(-1, Categoria.indexOfId(Collections.emptyList(), 1));
    }

    private static Categoria categoria(int id) {
        Categoria categoria = new Categoria();
        categoria.setId(id);
        return categoria;
    }
}
