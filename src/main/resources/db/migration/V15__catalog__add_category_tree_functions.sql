-- ========================================
-- Catalog Context - Category Tree Functions
-- ========================================
-- PostgreSQL functions for hierarchical category navigation

-- Get full path from root to given category
CREATE OR REPLACE FUNCTION catalog.get_category_path(p_category_id UUID)
RETURNS TABLE(id UUID, name VARCHAR, depth INT, slug VARCHAR) AS $$
    WITH RECURSIVE path AS (
        SELECT c.id, c.name, c.depth, c.slug, c.parent_id
        FROM catalog.categories c
        WHERE c.id = p_category_id

        UNION ALL

        SELECT c.id, c.name, c.depth, c.slug, c.parent_id
        FROM catalog.categories c
        INNER JOIN path p ON c.id = p.parent_id
    )
    SELECT path.id, path.name, path.depth, path.slug
    FROM path
    ORDER BY path.depth ASC;
$$ LANGUAGE SQL STABLE;

-- Get all descendant categories of a given category
CREATE OR REPLACE FUNCTION catalog.get_descendant_categories(p_category_id UUID)
RETURNS TABLE(id UUID, name VARCHAR, depth INT, slug VARCHAR, parent_id UUID) AS $$
    WITH RECURSIVE descendants AS (
        SELECT c.id, c.name, c.depth, c.slug, c.parent_id
        FROM catalog.categories c
        WHERE c.parent_id = p_category_id

        UNION ALL

        SELECT c.id, c.name, c.depth, c.slug, c.parent_id
        FROM catalog.categories c
        INNER JOIN descendants d ON c.parent_id = d.id
    )
    SELECT descendants.id, descendants.name, descendants.depth, descendants.slug, descendants.parent_id
    FROM descendants
    ORDER BY descendants.depth ASC, descendants.name ASC;
$$ LANGUAGE SQL STABLE;

-- Validate that setting a new parent won't create a cycle
CREATE OR REPLACE FUNCTION catalog.validate_no_cycle(p_category_id UUID, p_new_parent_id UUID)
RETURNS BOOLEAN AS $$
DECLARE
    v_current_id UUID;
BEGIN
    IF p_new_parent_id IS NULL THEN
        RETURN TRUE;
    END IF;

    IF p_category_id = p_new_parent_id THEN
        RETURN FALSE;
    END IF;

    v_current_id := p_new_parent_id;
    WHILE v_current_id IS NOT NULL LOOP
        SELECT parent_id INTO v_current_id FROM catalog.categories WHERE id = v_current_id;
        IF v_current_id = p_category_id THEN
            RETURN FALSE;
        END IF;
    END LOOP;

    RETURN TRUE;
END;
$$ LANGUAGE plpgsql STABLE;

-- Update depth for categories based on parent hierarchy
CREATE OR REPLACE FUNCTION catalog.calculate_category_depth()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.parent_id IS NULL THEN
        NEW.depth := 0;
    ELSE
        SELECT depth + 1 INTO NEW.depth FROM catalog.categories WHERE id = NEW.parent_id;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS calculate_category_depth_trigger ON catalog.categories;
CREATE TRIGGER calculate_category_depth_trigger
    BEFORE INSERT OR UPDATE OF parent_id ON catalog.categories
    FOR EACH ROW EXECUTE FUNCTION catalog.calculate_category_depth();
