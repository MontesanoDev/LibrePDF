/*
 * LibrePDF - A lightweight, native tool for manipulating PDF files.
 * Copyright (C) 2026 Leonardo Montemurro
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package it.leonardomontemurro.librepdf.ui;

import it.leonardomontemurro.librepdf.util.I18N;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.io.File;
import java.util.List;
import java.util.function.BiConsumer;

public class FileView {
    private static final PseudoClass DRAGGING = PseudoClass.getPseudoClass("dragging");
    private static final PseudoClass DROP_TARGET = PseudoClass.getPseudoClass("drop-target");
    private final BorderPane borderPane = new BorderPane();
    private final FlowPane flowPane = new FlowPane();
    private final Region insertionLine = new Region();
    private final ScrollPane scrollPane = new ScrollPane();
    private final VBox sideRight = new VBox();
    private final Button operationButton = new Button();
    private final Label operationName = new Label();
    private final Label descriptionName = new Label();
    private final VBox metadataFields = new VBox(8);
    private final TextField author = new TextField();
    private final TextField title = new TextField();
    private final TextField keywords = new TextField();
    private final CheckBox nuclearMetadata = new CheckBox();
    private final HBox converterBox = new HBox();
    private final VBox converterOptions = new VBox(15);
    private final VBox splitOptions = new VBox(15);
    private final CheckBox splitAllPages = new CheckBox();
    private final HBox splitCheckBox = new HBox(15);
    private final QualitySlider qualitySlider = new QualitySlider();
    private final SplitField splitField = new SplitField();
    private final PassField passwordField = new PassField();
    private Runnable onOperationStarted;
    private ParallelTransition reorderAnimation;
    private FileCard grabbedCard;
    private Point2D grabPoint;
    private Node markedCard;

    public FileView() {
        initializeFileViewScene();
    }

    public void initializeFileViewScene() {
        buildFlowPane();
        buildScrollPane();
        buildBorderPane();
        handleBlankPassword();
    }

    private void buildBorderPane() {
        borderPane.setCenter(scrollPane);
        borderPane.setRight(sideRight);
    }

    void buildSideRight(javafx.beans.property.ReadOnlyDoubleProperty parentWidth) {
        buildSideBar(parentWidth);

        operationName.getStyleClass().add("operationName");
        descriptionName.setWrapText(true);
        buildMetadataInputFields();
        buildConverterOptions();
        buildSplitRange();

        operationButton.getStyleClass().add("operationButton");
        operationButton.setText(I18N.get("ui.execute"));
        operationButton.setOnAction(_ -> onOperationStarted.run());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Region topSpacer = new Region();
        VBox.setVgrow(topSpacer, Priority.ALWAYS);

        sideRight.getChildren().addAll(operationName, descriptionName, topSpacer, metadataFields,
                passwordField.getPasswordField(), converterOptions, splitOptions, spacer, operationButton);

        sideRight.setPadding(new Insets(50, 20, 50, 20));
    }

    private void buildSideBar(javafx.beans.property.ReadOnlyDoubleProperty parentWidth) {
        sideRight.setAlignment(Pos.CENTER);
        sideRight.prefWidthProperty().bind(parentWidth.divide(4));
        sideRight.minWidthProperty().bind(sideRight.prefWidthProperty());
        sideRight.maxWidthProperty().bind(sideRight.prefWidthProperty());
        sideRight.setPadding(new Insets(0,50,0,50));
        sideRight.getStyleClass().add("sideBar");
    }

    private void buildScrollPane() {
        insertionLine.getStyleClass().add("insertionLine");
        insertionLine.setManaged(false);
        insertionLine.setMouseTransparent(true);
        insertionLine.setVisible(false);
        scrollPane.setContent(new StackPane(flowPane, insertionLine));
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);

        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setPannable(true);

        scrollPane.setPadding(new Insets(70,10,10,10));
    }

    private void buildFlowPane() {
        flowPane.setAlignment(Pos.CENTER);
        flowPane.setHgap(30);
        flowPane.setVgap(30);
    }

    private void buildSplitRange() {
        Label splitInfo = new Label(I18N.get("split.global.info"));
        splitInfo.getStyleClass().add("LabelInfo");
        splitInfo.setAlignment(Pos.CENTER);

        Label splitAllLabel = new Label(I18N.get("split.all.pages"));

        splitCheckBox.getChildren().addAll(splitAllLabel, splitAllPages);
        splitCheckBox.setAlignment(Pos.CENTER_RIGHT);
        splitCheckBox.setPadding(new Insets(0,10,0,0));

        splitField.disableProperty().bind(splitAllPages.selectedProperty());

        splitOptions.getChildren().addAll(splitInfo, splitField, splitCheckBox);
        splitOptions.setPadding(new Insets(0,20,0,20));
        splitOptions.setAlignment(Pos.CENTER);
        splitOptions.managedProperty().bind(splitOptions.visibleProperty());
        splitOptions.setVisible(false);
    }

    private void buildMetadataInputFields() {
        title.setAlignment(Pos.CENTER);
        title.setPromptText(I18N.get("ui.metadata.title"));
        author.setAlignment(Pos.CENTER);
        author.setPromptText(I18N.get("ui.metadata.author"));
        keywords.setAlignment(Pos.CENTER);
        keywords.setPromptText(I18N.get("ui.metadata.keywords"));

        HBox hbox = new HBox();
        hbox.setPadding(new Insets(10, 20, 0, 0));
        hbox.setAlignment(Pos.BASELINE_RIGHT);
        hbox.setSpacing(10);

        Label nuclearLabel = new Label(I18N.get("ui.metadata.clean_all"));
        nuclearMetadata.setCursor(Cursor.HAND);
        hbox.getChildren().addAll(nuclearLabel, nuclearMetadata);

        metadataFields.setPadding(new Insets(0,20,0,20));
        metadataFields.setSpacing(15);
        metadataFields.getChildren().addAll(title,author,keywords,hbox);
        metadataFields.setVisible(false);
        metadataFields.managedProperty().bind(metadataFields.visibleProperty());

        addListenerInputFields();
    }

    private void buildConverterOptions() {
        Label label = new Label(I18N.get("slider.info"));
        label.getStyleClass().add("LabelInfo");
        converterBox.getChildren().add(qualitySlider);
        converterBox.setAlignment(Pos.CENTER);
        converterOptions.setAlignment(Pos.CENTER);
        converterOptions.managedProperty().bind(converterOptions.visibleProperty());
        converterOptions.getChildren().addAll(label,converterBox);
        converterOptions.setVisible(false);
    }

    private void addListenerInputFields() {
        nuclearMetadata.selectedProperty().addListener((_, _, selected) -> {
            title.setDisable(selected);
            author.setDisable(selected);
            keywords.setDisable(selected);
        });
    }

    void hideInputFields() {
        passwordField.setPasswordFieldVisible(false);
        setMetadataInfoVisible(false);
        setConverterOptionsVisible(false);
        setSplitOptionsVisible(false);
    }

    void setSplitOptionsVisible(boolean visible) {
        splitOptions.setVisible(visible);
    }

    void setMetadataInfoVisible(Boolean visible) {
        metadataFields.setVisible(visible);
    }

    TextField buildCard(File file, int count, BiConsumer<Integer, Integer> onReorder) {
        FileCard card = new FileCard(file, count);
        enableCardReorder(card, onReorder);
        flowPane.getChildren().add(card);
        return card.getTextFields();
    }

    private void enableCardReorder(FileCard card, BiConsumer<Integer, Integer> onReorder) {
        card.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            TextField order = card.getTextFields();
            if (event.getButton() != MouseButton.PRIMARY
                    || (order.isEditable() && order.contains(order.sceneToLocal(event.getSceneX(), event.getSceneY())))) {
                return;
            }
            if (reorderAnimation != null) {
                reorderAnimation.jumpTo(reorderAnimation.getTotalDuration());
            }
            grabbedCard = card;
            grabPoint = flowPane.sceneToLocal(event.getSceneX(), event.getSceneY());
            card.pseudoClassStateChanged(DRAGGING, true);
            card.setViewOrder(-1);
            scrollPane.setPannable(false);
        });

        card.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {
            if (card == grabbedCard && !event.isStillSincePress()) {
                Point2D point = flowPane.sceneToLocal(event.getSceneX(), event.getSceneY());
                card.setTranslateX(point.getX() - grabPoint.getX());
                card.setTranslateY(point.getY() - grabPoint.getY());
                showDrop(findDrop(card, point));
                event.consume();
            }
        });

        card.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            if (event.getButton() != MouseButton.PRIMARY || card != grabbedCard) {
                return;
            }
            releaseCard();
            if (event.isStillSincePress()) {
                return;
            }
            Drop drop = findDrop(card, flowPane.sceneToLocal(event.getSceneX(), event.getSceneY()));
            int from = flowPane.getChildren().indexOf(card);
            int to = drop == null ? from : drop.index();
            animateReorder(from, to);
            if (from != to) {
                onReorder.accept(from, to);
            }
            event.consume();
        });
    }

    private record Drop(Node target, boolean after, int index) {}

    private Drop findDrop(FileCard source, Point2D point) {
        var cards = flowPane.getChildren();
        int from = cards.indexOf(source);
        double x = point.getX();
        double y = point.getY();
        Node viewport = scrollPane.lookup(".viewport");
        Point2D viewportPoint = viewport.sceneToLocal(flowPane.localToScene(point));
        if (!viewport.contains(viewportPoint)) {
            return null;
        }
        for (int i = 0; i < cards.size(); i++) {
            Node target = cards.get(i);
            if (target == source) {
                continue;
            }
            Bounds bounds = target.getLayoutBounds();
            double left = target.getLayoutX();
            double right = left + bounds.getWidth();
            double top = target.getLayoutY();
            if (x < left - flowPane.getHgap() / 2 || x > right + flowPane.getHgap() / 2
                    || y < top - flowPane.getVgap() / 2 || y > top + bounds.getHeight() + flowPane.getVgap() / 2) {
                continue;
            }
            // Inside a card, take its position. In a gap, insert at the facing edge.
            boolean after = x > right || (x >= left && from < i);
            int index = i + (after ? 1 : 0);
            if (from < index) {
                index--;
            }
            return index == from ? null : new Drop(target, after, index);
        }
        return null;
    }

    private void showDrop(Drop drop) {
        if (markedCard != null) {
            markedCard.pseudoClassStateChanged(DROP_TARGET, false);
        }
        markedCard = drop == null ? null : drop.target();
        insertionLine.setVisible(drop != null);
        if (drop != null) {
            markedCard.pseudoClassStateChanged(DROP_TARGET, true);
            Bounds bounds = markedCard.getLayoutBounds();
            double edge = markedCard.getLayoutX() + (drop.after() ? bounds.getWidth() + 2 : -6);
            double x = Math.clamp(edge, 0, Math.max(0, flowPane.getWidth() - 4));
            insertionLine.resizeRelocate(x, markedCard.getLayoutY(), 4, bounds.getHeight());
        }
    }

    private void releaseCard() {
        if (grabbedCard != null) {
            grabbedCard.pseudoClassStateChanged(DRAGGING, false);
            grabbedCard.setViewOrder(0);
            grabbedCard = null;
        }
        scrollPane.setPannable(true);
        showDrop(null);
    }

    private void animateReorder(int from, int to) {
        var cards = flowPane.getChildren();
        List<Node> previousOrder = List.copyOf(cards);
        List<Point2D> previousPositions = previousOrder.stream()
                .map(card -> new Point2D(card.getLayoutX() + card.getTranslateX(),
                        card.getLayoutY() + card.getTranslateY()))
                .toList();
        if (reorderAnimation != null) {
            reorderAnimation.stop();
        }
        if (from != to) {
            cards.add(to, cards.remove(from));
        }
        flowPane.layout();

        reorderAnimation = new ParallelTransition();
        for (int i = 0; i < previousOrder.size(); i++) {
            Node card = previousOrder.get(i);
            Point2D position = previousPositions.get(i);
            card.setTranslateX(position.getX() - card.getLayoutX());
            card.setTranslateY(position.getY() - card.getLayoutY());

            TranslateTransition slide = new TranslateTransition(Duration.millis(180), card);
            slide.setToX(0);
            slide.setToY(0);
            slide.setInterpolator(Interpolator.EASE_OUT);
            reorderAnimation.getChildren().add(slide);
        }
        reorderAnimation.play();
    }

    private void handleBlankPassword() {
        operationButton.disableProperty().bind(
            passwordField.bindBlankPassword()
        );
    }

    List<int[]> getSplitRange() {
        return splitField.getRanges();
    }

    boolean isSplitAllPagesSelected() {
        return splitAllPages.isSelected();
    }

    String getMetadataTitle() { return title.getText(); }
    String getMetadataAuthor() { return author.getText(); }
    String getMetadataKeywords() { return keywords.getText(); }
    boolean isNuclearMetadata() { return nuclearMetadata.isSelected(); }

    void setOnOperationStarted(Runnable callback) {
        this.onOperationStarted = callback;
    }

    void setFileViewVisible(Boolean visible) {
        borderPane.setVisible(visible);
    }

    BorderPane getBorderPane() {
        return borderPane;
    }

    void setConverterOptionsVisible(Boolean visible) {
        converterOptions.setVisible(visible);
    }

    int getDpi() {
        return qualitySlider.getSelectedDPI();
    }

    void clearFlowPane() {
        releaseCard();
        if (reorderAnimation != null) {
            reorderAnimation.stop();
            reorderAnimation = null;
        }
        flowPane.getChildren().clear();
    }

    void setPasswordFieldVisible(boolean visible) {
        passwordField.setPasswordFieldVisible(visible);
    }

    void setUnlockFieldVisible(boolean visible) {
        passwordField.setUnlockFieldVisible(visible);
    }

    char[] getPassword() {
        return passwordField.getPassword();
    }

    void clearPassword() {
        passwordField.clearPassword();
    }

    void setOperationName(String name, String description){
        operationName.setText(name.toUpperCase());
        descriptionName.setText(description);
        operationName.setTextAlignment(TextAlignment.CENTER);
        descriptionName.setTextAlignment(TextAlignment.CENTER);
    }
}
