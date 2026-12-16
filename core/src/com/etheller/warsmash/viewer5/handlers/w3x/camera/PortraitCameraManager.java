package com.etheller.warsmash.viewer5.handlers.w3x.camera;

import com.etheller.warsmash.viewer5.handlers.mdx.MdxComplexInstance;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxModel;

public final class PortraitCameraManager extends CameraManager {
	public com.etheller.warsmash.viewer5.handlers.mdx.Camera modelCamera;
	protected MdxComplexInstance modelInstance;
	private final float[] rollTemp = new float[1];
	private final com.badlogic.gdx.math.Vector3 rolledUp = new com.badlogic.gdx.math.Vector3();
	private final com.badlogic.gdx.math.Vector3 rollAxis = new com.badlogic.gdx.math.Vector3();
	private float fitRadius;
	private MdxModel fitModel;

	@Override
	public void updateCamera() {
		if (this.modelCamera == null) {
			fitToModel();
		}
		this.quatHeap.idt();
		this.quatHeap.setFromAxisRad(0, 0, 1, this.horizontalAngle);
		this.quatHeap2.idt();
		this.quatHeap2.setFromAxisRad(1, 0, 0, this.verticalAngle);
		this.quatHeap.mul(this.quatHeap2);

		this.position.set(0, 0, 1);
		this.quatHeap.transform(this.position);
		this.position.scl(this.distance);
		this.position = this.position.add(this.target);
		if (this.modelCamera != null) {
			this.modelCamera.getPositionTranslation(this.cameraPositionTemp, this.modelInstance.sequence,
					this.modelInstance.frame, this.modelInstance.counter);
			this.modelCamera.getTargetTranslation(this.cameraTargetTemp, this.modelInstance.sequence,
					this.modelInstance.frame, this.modelInstance.counter);

			this.position.set(this.modelCamera.position);
			this.target.set(this.modelCamera.targetPosition);

			this.position.add(this.cameraPositionTemp[0], this.cameraPositionTemp[1], this.cameraPositionTemp[2]);
			this.target.add(this.cameraTargetTemp[0], this.cameraTargetTemp[1], this.cameraTargetTemp[2]);
			this.camera.perspective(this.modelCamera.fieldOfView * 0.75f, this.camera.getAspect(),
					this.modelCamera.nearClippingPlane, this.modelCamera.farClippingPlane);
		}
		else if (this.fitRadius > 0) {
			this.camera.perspective(70, this.camera.getAspect(), this.distance * 0.1f, this.distance * 10);
		}
		else {
			this.camera.perspective(70, this.camera.getAspect(), 100, 5000);
		}

		this.camera.moveToAndFace(this.position, this.target, rolledUp());
	}

	/** The up direction turned about the view axis by the roll the camera's track gives, which is none for most. */
	private com.badlogic.gdx.math.Vector3 rolledUp() {
		if (this.modelCamera == null) {
			return this.worldUp;
		}
		this.modelCamera.getRotation(this.rollTemp, this.modelInstance.sequence, this.modelInstance.frame,
				this.modelInstance.counter);
		if (this.rollTemp[0] == 0f) {
			return this.worldUp;
		}
		this.rolledUp.set(this.worldUp).rotateRad(this.rollAxis.set(this.target).sub(this.position).nor(),
				this.rollTemp[0]);
		return this.rolledUp;
	}

	public void setModelInstance(final MdxComplexInstance modelInstance, final MdxModel portraitModel) {
		this.modelInstance = modelInstance;
		this.fitModel = null;
		this.fitRadius = 0;
		if (modelInstance == null) {
			this.modelCamera = null;
		}
		else if ((portraitModel != null) && (portraitModel.getCameras().size() > 0)) {
			this.modelCamera = portraitModel.getPrimaryCamera();
		}
		else {
			// A model with no camera of its own must not keep the previous unit's camera, and is seen whole from the
			// front, as far away as its size needs, where the plain camera would show a small or large model as a dot
			// or as a wall.
			this.modelCamera = null;
			this.fitModel = portraitModel;
			this.target.set(0, 0, 0);
			this.horizontalAngle = 0;
			this.verticalAngle = (float) Math.toRadians(34);
			this.distance = 1650;
			fitToModel();
		}
	}

	/** Frames the model by its bounds once they are known, which a model read on a helper thread has later. */
	private void fitToModel() {
		if ((this.fitModel == null) || (this.fitRadius > 0) || (this.fitModel.bounds.r <= 0)) {
			return;
		}
		this.fitRadius = this.fitModel.bounds.r;
		this.target.set(this.fitModel.bounds.x, this.fitModel.bounds.y, this.fitModel.bounds.z);
		this.horizontalAngle = (float) (Math.PI / 2);
		this.verticalAngle = (float) Math.toRadians(20);
		this.distance = this.fitRadius * 2.2f;
	}
}
