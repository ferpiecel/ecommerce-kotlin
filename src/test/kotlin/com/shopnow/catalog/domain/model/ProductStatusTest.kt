package com.shopnow.catalog.domain.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ProductStatusTest : StringSpec({

    "DRAFT can transition to ACTIVE" {
        ProductStatus.DRAFT.canTransitionTo(ProductStatus.ACTIVE) shouldBe true
    }

    "DRAFT can transition to DELETED" {
        ProductStatus.DRAFT.canTransitionTo(ProductStatus.DELETED) shouldBe true
    }

    "DRAFT cannot transition to INACTIVE" {
        ProductStatus.DRAFT.canTransitionTo(ProductStatus.INACTIVE) shouldBe false
    }

    "ACTIVE can transition to INACTIVE" {
        ProductStatus.ACTIVE.canTransitionTo(ProductStatus.INACTIVE) shouldBe true
    }

    "ACTIVE can transition to DELETED" {
        ProductStatus.ACTIVE.canTransitionTo(ProductStatus.DELETED) shouldBe true
    }

    "ACTIVE cannot transition to DRAFT" {
        ProductStatus.ACTIVE.canTransitionTo(ProductStatus.DRAFT) shouldBe false
    }

    "INACTIVE can transition to ACTIVE" {
        ProductStatus.INACTIVE.canTransitionTo(ProductStatus.ACTIVE) shouldBe true
    }

    "INACTIVE can transition to DELETED" {
        ProductStatus.INACTIVE.canTransitionTo(ProductStatus.DELETED) shouldBe true
    }

    "DELETED cannot transition to any state" {
        ProductStatus.DELETED.canTransitionTo(ProductStatus.DRAFT) shouldBe false
        ProductStatus.DELETED.canTransitionTo(ProductStatus.ACTIVE) shouldBe false
        ProductStatus.DELETED.canTransitionTo(ProductStatus.INACTIVE) shouldBe false
        ProductStatus.DELETED.canTransitionTo(ProductStatus.DELETED) shouldBe false
    }
})
